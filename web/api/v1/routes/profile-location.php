<?php
// Viondate API route: save the authenticated user's country and city.
if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'profile-location') {
    header('Cache-Control: no-store');
    $authorization = (string)($_SERVER['HTTP_AUTHORIZATION'] ?? '');
    if (!preg_match('/^Bearer\\s+([a-f0-9]{64})$/i', $authorization, $matches)) {
        http_response_code(401); echo json_encode(['ok'=>false,'error'=>'unauthorized']); exit;
    }
    $input = json_decode((string)file_get_contents('php://input'), true);
    if (!is_array($input)) {
        http_response_code(400); echo json_encode(['ok'=>false,'error'=>'invalid_request']); exit;
    }
    $countryCode = strtoupper(trim((string)($input['country_code'] ?? '')));
    $countryName = trim((string)($input['country_name'] ?? ''));
    $cityName = trim((string)($input['city_name'] ?? ''));
    if (!preg_match('/^[A-Z]{2}$/', $countryCode)
        || mb_strlen($countryName) < 2 || mb_strlen($countryName) > 100
        || mb_strlen($cityName) < 1 || mb_strlen($cityName) > 120) {
        http_response_code(422); echo json_encode(['ok'=>false,'error'=>'validation_failed']); exit;
    }
    try {
        $session = $pdo->prepare("SELECT u.id FROM user_sessions s JOIN users u ON u.id=s.user_id WHERE s.token_hash=? AND s.revoked_at IS NULL AND s.expires_at>NOW() AND u.status='active' LIMIT 1");
        $session->execute([hash('sha256', $matches[1])]);
        $userId = (int)$session->fetchColumn();
        if ($userId < 1) {
            http_response_code(401); echo json_encode(['ok'=>false,'error'=>'session_expired']); exit;
        }
        $pdo->beginTransaction();
        $current = $pdo->prepare('SELECT country_code,city_name,location_changed_at FROM user_profiles WHERE user_id=? FOR UPDATE');
        $current->execute([$userId]);
        $profile = $current->fetch(PDO::FETCH_ASSOC) ?: [];
        $existingCountry = (string)($profile['country_code'] ?? '');
        $existingCity = (string)($profile['city_name'] ?? '');
        $lastLocationChange = $profile['location_changed_at'] ?? null;
        if ($existingCountry !== '' && $existingCountry !== $countryCode) {
            $pdo->rollBack();
            http_response_code(409); echo json_encode(['ok'=>false,'error'=>'country_locked']); exit;
        }
        if ($existingCity !== '' && $existingCity !== $cityName) {
            $cooldown = $pdo->prepare('SELECT TIMESTAMPDIFF(SECOND, ?, NOW())');
            $cooldown->execute([$lastLocationChange]);
            $elapsed = (int)$cooldown->fetchColumn();
            if ($lastLocationChange && $elapsed < 604800) {
                $remaining = 604800 - max(0, $elapsed);
                $pdo->rollBack();
                http_response_code(429); echo json_encode(['ok'=>false,'error'=>'city_change_cooldown','remaining_seconds'=>$remaining,'remaining_days'=>(int)ceil($remaining/86400)]); exit;
            }
        }
        $update = $pdo->prepare('UPDATE user_profiles SET country_code=COALESCE(NULLIF(country_code,\'\'),?),country_name=COALESCE(NULLIF(country_name,\'\'),?),city_name=?,location_changed_at=CASE WHEN city_name IS NULL OR city_name<>? THEN NOW() ELSE location_changed_at END WHERE user_id=?');
        $update->execute([$countryCode,$countryName,$cityName,$cityName,$userId]);
        viondate_refresh_profile_completion($pdo,$userId);
        $pdo->commit();
        echo json_encode(['ok'=>true,'status'=>'location_updated','country_code'=>$countryCode,'country_name'=>$countryName,'city_name'=>$cityName], JSON_UNESCAPED_UNICODE);
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) $pdo->rollBack();
        error_log('[Viondate] profile location: '.$e->getMessage());
        http_response_code(503); echo json_encode(['ok'=>false,'error'=>'location_update_unavailable']);
    }
    exit;
}
