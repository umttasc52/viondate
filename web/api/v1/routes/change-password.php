<?php
// Viondate API route: authenticated password change.
if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'change-password') {
    header('Cache-Control: no-store');
    $authorization = (string)($_SERVER['HTTP_AUTHORIZATION'] ?? '');
    if (!preg_match('/^Bearer\\s+([a-f0-9]{64})$/i', $authorization, $matches)) {
        http_response_code(401);
        echo json_encode(['ok'=>false,'error'=>'unauthorized']);
        exit;
    }

    $input = json_decode((string)file_get_contents('php://input'), true);
    $currentPassword = (string)($input['current_password'] ?? '');
    $newPassword = (string)($input['new_password'] ?? '');
    if ($currentPassword === '' || strlen($currentPassword) > 200
        || strlen($newPassword) < 8 || strlen($newPassword) > 200
        || hash_equals($currentPassword, $newPassword)) {
        http_response_code(422);
        echo json_encode(['ok'=>false,'error'=>'invalid_request']);
        exit;
    }

    try {
        $tokenHash = hash('sha256', $matches[1]);
        $pdo->beginTransaction();
        $query = $pdo->prepare("SELECT u.id,u.password_hash FROM user_sessions s
            JOIN users u ON u.id=s.user_id
            WHERE s.token_hash=? AND s.revoked_at IS NULL AND s.expires_at>NOW()
              AND u.status='active' LIMIT 1 FOR UPDATE");
        $query->execute([$tokenHash]);
        $user = $query->fetch();

        if (!$user) {
            $pdo->rollBack();
            http_response_code(401);
            echo json_encode(['ok'=>false,'error'=>'session_expired']);
            exit;
        }
        if (!password_verify($currentPassword, (string)$user['password_hash'])) {
            $pdo->rollBack();
            http_response_code(403);
            echo json_encode(['ok'=>false,'error'=>'current_password_incorrect']);
            exit;
        }

        $pdo->prepare('UPDATE users SET password_hash=? WHERE id=?')
            ->execute([password_hash($newPassword, PASSWORD_DEFAULT), (int)$user['id']]);
        // Require a fresh login on every device after a credential change.
        $pdo->prepare('UPDATE user_sessions SET revoked_at=NOW() WHERE user_id=? AND revoked_at IS NULL')
            ->execute([(int)$user['id']]);
        $pdo->commit();

        echo json_encode(['ok'=>true,'status'=>'password_changed']);
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) $pdo->rollBack();
        error_log('[Viondate] password change: '.$e->getMessage());
        http_response_code(503);
        echo json_encode(['ok'=>false,'error'=>'password_change_unavailable']);
    }
    exit;
}
