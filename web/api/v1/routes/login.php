<?php
// Viondate API route: login
if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'login') {
    header('Cache-Control: no-store');
    $input = json_decode((string)file_get_contents('php://input'), true);
    $email = strtolower(trim((string)($input['email'] ?? '')));
    $password = (string)($input['password'] ?? '');
    if (!filter_var($email, FILTER_VALIDATE_EMAIL) || $password === '' || strlen($password) > 200) {
        http_response_code(422); echo json_encode(['ok'=>false,'error'=>'invalid_request']); exit;
    }

    $identityHash = hash('sha256', $email);
    try {
        if (viondate_api_rate_limited('mobile-login', 8, 15, $identityHash, false)) {
            http_response_code(429); echo json_encode(['ok'=>false,'error'=>'too_many_requests']); exit;
        }
        $q = $pdo->prepare("SELECT id,username,email,password_hash,email_verified_at,status FROM users WHERE email=? LIMIT 1");
        $q->execute([$email]); $user = $q->fetch();
        $valid = $user && password_verify($password, (string)$user['password_hash'])
            && (string)$user['status'] === 'active';
        if (!$valid) {
            viondate_api_rate_limited('mobile-login', 8, 15, $identityHash, true);
            http_response_code(401); echo json_encode(['ok'=>false,'error'=>'invalid_credentials']); exit;
        }

        $token = bin2hex(random_bytes(32));
        $session = $pdo->prepare("INSERT INTO user_sessions(user_id,token_hash,expires_at,created_at) VALUES(?,?,DATE_ADD(NOW(), INTERVAL 30 DAY),NOW())");
        $session->execute([(int)$user['id'], hash('sha256', $token)]);
        $profileQuery = $pdo->prepare('SELECT first_name,last_name,bio,profile_completed FROM user_profiles WHERE user_id=? LIMIT 1');
        $profileQuery->execute([(int)$user['id']]); $profile = $profileQuery->fetch() ?: [];
        echo json_encode(['ok'=>true,'token'=>$token,'expires_in'=>2592000,'user'=>[
            'id'=>(int)$user['id'],'username'=>(string)$user['username'],'email'=>(string)$user['email'],
            'first_name'=>(string)($profile['first_name'] ?? ''),'last_name'=>(string)($profile['last_name'] ?? ''),
            'bio'=>(string)($profile['bio'] ?? ''),'profile_completed'=>(bool)($profile['profile_completed'] ?? false),'email_verified'=>!empty($user['email_verified_at'])
        ]], JSON_UNESCAPED_UNICODE);
    } catch (Throwable $e) {
        error_log('[Viondate] login: '.$e->getMessage());
        http_response_code(503); echo json_encode(['ok'=>false,'error'=>'login_unavailable']);
    }
    exit;
}
