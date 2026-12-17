<?php
// Viondate API route: me
if ($_SERVER['REQUEST_METHOD'] === 'GET' && $action === 'me') {
    header('Cache-Control: no-store');
    $authorization = (string)($_SERVER['HTTP_AUTHORIZATION'] ?? '');
    if (!preg_match('/^Bearer\s+([a-f0-9]{64})$/i', $authorization, $matches)) {
        http_response_code(401); echo json_encode(['ok'=>false,'error'=>'unauthorized']); exit;
    }
    try {
        $hash = hash('sha256', $matches[1]);
        $q = $pdo->prepare("SELECT u.id,u.username,u.email,u.email_verified_at,p.first_name,p.last_name,p.bio,p.gender,p.sexual_orientation,p.country_code,p.country_name,p.city_name,p.profile_completed
            FROM user_sessions s JOIN users u ON u.id=s.user_id
            LEFT JOIN user_profiles p ON p.user_id=u.id
            WHERE s.token_hash=? AND s.revoked_at IS NULL AND s.expires_at>NOW() AND u.status='active' LIMIT 1");
        $q->execute([$hash]); $user = $q->fetch();
        if (!$user) { http_response_code(401); echo json_encode(['ok'=>false,'error'=>'session_expired']); exit; }
        $pdo->prepare('UPDATE user_sessions SET last_used_at=NOW() WHERE token_hash=?')->execute([$hash]);
        $user['id']=(int)$user['id'];
        $user['profile_completed']=viondate_refresh_profile_completion($pdo,(int)$user['id']);
        $user['email_verified']=!empty($user['email_verified_at']); unset($user['email_verified_at']);
        echo json_encode(['ok'=>true,'user'=>$user], JSON_UNESCAPED_UNICODE);
    } catch (Throwable $e) {
        error_log('[Viondate] current user: '.$e->getMessage());
        http_response_code(503); echo json_encode(['ok'=>false,'error'=>'session_unavailable']);
    }
    exit;
}

