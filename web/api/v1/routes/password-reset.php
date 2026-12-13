<?php
// Viondate API route: password reset request and completion.
if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'request-password-reset') {
    header('Cache-Control: no-store');
    $input = json_decode((string)file_get_contents('php://input'), true);
    $email = strtolower(trim((string)($input['email'] ?? '')));
    if (!filter_var($email, FILTER_VALIDATE_EMAIL) || strlen($email) > 190) {
        http_response_code(422);
        echo json_encode(['ok'=>false,'error'=>'invalid_request']);
        exit;
    }
    try {
        if (viondate_api_rate_limited('password-reset-request', 3, 15, hash('sha256', $email))) {
            http_response_code(429);
            echo json_encode(['ok'=>false,'error'=>'too_many_requests']);
            exit;
        }
        $q = $pdo->prepare("SELECT id FROM users WHERE email=? AND status='active' LIMIT 1");
        $q->execute([$email]);
        $user = $q->fetch();
        if ($user) {
            $userId = (int)$user['id'];
            $code = (string)random_int(100000, 999999);
            $pdo->beginTransaction();
            $pdo->prepare('UPDATE password_resets SET used_at=NOW() WHERE user_id=? AND used_at IS NULL')->execute([$userId]);
            $pdo->prepare('INSERT INTO password_resets(user_id,code_hash,attempts,expires_at,created_at) VALUES(?,?,0,DATE_ADD(NOW(), INTERVAL 10 MINUTE),NOW())')
                ->execute([$userId, password_hash($code, PASSWORD_DEFAULT)]);
            $pdo->commit();
            try {
                viondate_send_mail(
                    $config,
                    $email,
                    'Viondate password reset code',
                    "Your Viondate password reset code is: {$code}\n\nIt expires in 10 minutes. If you did not request this, ignore this email."
                );
            } catch (Throwable $mailError) {
                $pdo->prepare('UPDATE password_resets SET used_at=NOW() WHERE user_id=? AND used_at IS NULL')->execute([$userId]);
                error_log('[Viondate] password reset email delivery failed: '.$mailError->getMessage());
            }
        }
        echo json_encode(['ok'=>true,'status'=>'reset_request_received']);
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) $pdo->rollBack();
        error_log('[Viondate] password reset request: '.$e->getMessage());
        http_response_code(503);
        echo json_encode(['ok'=>false,'error'=>'password_reset_unavailable']);
    }
    exit;
}

if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'reset-password') {
    header('Cache-Control: no-store');
    $input = json_decode((string)file_get_contents('php://input'), true);
    $email = strtolower(trim((string)($input['email'] ?? '')));
    $code = trim((string)($input['code'] ?? ''));
    $password = (string)($input['new_password'] ?? '');
    if (!filter_var($email, FILTER_VALIDATE_EMAIL) || strlen($email) > 190
        || !preg_match('/^[0-9]{6}$/', $code) || strlen($password) < 8 || strlen($password) > 200) {
        http_response_code(422);
        echo json_encode(['ok'=>false,'error'=>'invalid_request']);
        exit;
    }
    try {
        $identityHash = hash('sha256', $email);
        if (viondate_api_rate_limited('password-reset-complete', 8, 15, $identityHash)) {
            http_response_code(429);
            echo json_encode(['ok'=>false,'error'=>'too_many_requests']);
            exit;
        }
        $pdo->beginTransaction();
        $q = $pdo->prepare("SELECT pr.id,pr.user_id,pr.code_hash,pr.attempts FROM password_resets pr JOIN users u ON u.id=pr.user_id WHERE u.email=? AND u.status='active' AND pr.used_at IS NULL AND pr.expires_at>NOW() ORDER BY pr.id DESC LIMIT 1 FOR UPDATE");
        $q->execute([$email]);
        $reset = $q->fetch();
        if (!$reset || (int)$reset['attempts'] >= 5 || !password_verify($code, (string)$reset['code_hash'])) {
            if ($reset) {
                $attempts = (int)$reset['attempts'] + 1;
                $pdo->prepare('UPDATE password_resets SET attempts=?,used_at=IF(? >= 5,NOW(),used_at) WHERE id=?')
                    ->execute([$attempts, $attempts, (int)$reset['id']]);
            }
            $pdo->commit();
            http_response_code(400);
            echo json_encode(['ok'=>false,'error'=>'invalid_or_expired_reset_code']);
            exit;
        }
        $userId = (int)$reset['user_id'];
        $pdo->prepare('UPDATE users SET password_hash=? WHERE id=?')
            ->execute([password_hash($password, PASSWORD_DEFAULT), $userId]);
        $pdo->prepare('UPDATE password_resets SET used_at=NOW() WHERE user_id=? AND used_at IS NULL')->execute([$userId]);
        $pdo->prepare('UPDATE user_sessions SET revoked_at=NOW() WHERE user_id=? AND revoked_at IS NULL')->execute([$userId]);
        $pdo->commit();
        echo json_encode(['ok'=>true,'status'=>'password_reset']);
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) $pdo->rollBack();
        error_log('[Viondate] password reset completion: '.$e->getMessage());
        http_response_code(503);
        echo json_encode(['ok'=>false,'error'=>'password_reset_unavailable']);
    }
    exit;
}
