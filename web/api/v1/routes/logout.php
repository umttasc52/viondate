<?php
// Viondate API route: logout
if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'logout') {
    header('Cache-Control: no-store');
    $authorization = (string)($_SERVER['HTTP_AUTHORIZATION'] ?? '');
    if (preg_match('/^Bearer\s+([a-f0-9]{64})$/i', $authorization, $matches)) {
        try {
            $pdo->prepare('UPDATE user_sessions SET revoked_at=NOW() WHERE token_hash=? AND revoked_at IS NULL')
                ->execute([hash('sha256', $matches[1])]);
        } catch (Throwable $e) {
            error_log('[Viondate] logout: '.$e->getMessage());
            http_response_code(503); echo json_encode(['ok'=>false,'error'=>'logout_unavailable']); exit;
        }
    }
    echo json_encode(['ok'=>true]); exit;
}

