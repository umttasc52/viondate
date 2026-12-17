<?php
// Viondate API route: update-profile
if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'update-profile') {
    header('Cache-Control: no-store');
    $authorization = (string)($_SERVER['HTTP_AUTHORIZATION'] ?? '');
    if (!preg_match('/^Bearer\\s+([a-f0-9]{64})$/i', $authorization, $matches)) {
        http_response_code(401); echo json_encode(['ok'=>false,'error'=>'unauthorized']); exit;
    }
    $input = json_decode((string)file_get_contents('php://input'), true);
    if (!is_array($input)) {
        http_response_code(400); echo json_encode(['ok'=>false,'error'=>'invalid_request']); exit;
    }
    $username = strtolower(trim((string)($input['username'] ?? '')));
    $firstName = trim((string)($input['first_name'] ?? ''));
    $lastName = trim((string)($input['last_name'] ?? ''));
    $bio = trim((string)($input['bio'] ?? ''));
    $gender = trim((string)($input['gender'] ?? ''));
    $orientation = trim((string)($input['sexual_orientation'] ?? ''));
    $allowedOrientations = ['heterosexual','gay','lesbian','bisexual','pansexual','asexual','queer','questioning','prefer_not_to_say'];
    $allowedGenders = ['male','female','both','non_binary','other','prefer_not_to_say'];
    if (!preg_match('/^[a-z0-9_.]{3,32}$/', $username)
        || mb_strlen($firstName) < 2 || mb_strlen($firstName) > 80
        || mb_strlen($lastName) < 2 || mb_strlen($lastName) > 80
        || mb_strlen($bio) > 300
        || ($gender !== '' && !in_array($gender, ['male','female','both','non_binary','other','prefer_not_to_say'], true))
        || ($orientation !== '' && !in_array($orientation, $allowedOrientations, true))) {
        http_response_code(422); echo json_encode(['ok'=>false,'error'=>'validation_failed']); exit;
    }
    try {
        if (viondate_api_rate_limited('update-profile', 10, 60)) {
            http_response_code(429); echo json_encode(['ok'=>false,'error'=>'too_many_requests']); exit;
        }
        $pdo->beginTransaction();
        $session = $pdo->prepare("SELECT u.id FROM user_sessions s JOIN users u ON u.id=s.user_id WHERE s.token_hash=? AND s.revoked_at IS NULL AND s.expires_at>NOW() AND u.status='active' LIMIT 1 FOR UPDATE");
        $session->execute([hash('sha256', $matches[1])]);
        $userId = (int)$session->fetchColumn();
        if ($userId < 1) {
            $pdo->rollBack(); http_response_code(401); echo json_encode(['ok'=>false,'error'=>'session_expired']); exit;
        }
        $current = $pdo->prepare('SELECT u.username,p.gender FROM users u LEFT JOIN user_profiles p ON p.user_id=u.id WHERE u.id=? FOR UPDATE');
        $current->execute([$userId]);
        $currentProfile = $current->fetch(PDO::FETCH_ASSOC) ?: [];
        $currentUsername = (string)($currentProfile['username'] ?? '');
        $currentGender = (string)($currentProfile['gender'] ?? '');
        if ($currentUsername !== '' && $username !== $currentUsername) {
            $pdo->rollBack(); http_response_code(409); echo json_encode(['ok'=>false,'error'=>'username_locked']); exit;
        }
        if ($currentGender !== '' && $gender !== $currentGender) {
            $pdo->rollBack(); http_response_code(409); echo json_encode(['ok'=>false,'error'=>'gender_locked']); exit;
        }
        $duplicate = $pdo->prepare('SELECT id FROM users WHERE username=? AND id<>? LIMIT 1');
        $duplicate->execute([$username, $userId]);
        if ($duplicate->fetchColumn()) {
            $pdo->rollBack(); http_response_code(409); echo json_encode(['ok'=>false,'error'=>'username_already_taken']); exit;
        }
        $pdo->prepare('UPDATE users SET username=? WHERE id=?')->execute([$username, $userId]);
        $pdo->prepare('UPDATE user_profiles SET first_name=?,last_name=?,bio=?,gender=COALESCE(NULLIF(gender,\'\'),?),sexual_orientation=? WHERE user_id=?')
            ->execute([$firstName, $lastName, $bio !== '' ? $bio : null, $gender !== '' ? $gender : null, $orientation !== '' ? $orientation : null, $userId]);
        viondate_refresh_profile_completion($pdo,$userId);
        $pdo->commit();
        echo json_encode(['ok'=>true,'status'=>'profile_updated','user'=>[
            'username'=>$username,'first_name'=>$firstName,'last_name'=>$lastName,'bio'=>$bio,'gender'=>$gender,'sexual_orientation'=>$orientation
        ]], JSON_UNESCAPED_UNICODE);
    } catch (PDOException $e) {
        if ($pdo->inTransaction()) $pdo->rollBack();
        if ((string)$e->getCode() === '23000') {
            http_response_code(409); echo json_encode(['ok'=>false,'error'=>'username_already_taken']);
        } else {
            error_log('[Viondate] profile update: '.$e->getMessage());
            http_response_code(503); echo json_encode(['ok'=>false,'error'=>'profile_update_unavailable']);
        }
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) $pdo->rollBack();
        error_log('[Viondate] profile update: '.$e->getMessage());
        http_response_code(503); echo json_encode(['ok'=>false,'error'=>'profile_update_unavailable']);
    }
    exit;
}
