<?php
// Viondate API route: check-username
if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'check-username') {
    header('Cache-Control: no-store');
    header('Pragma: no-cache');
    $input = json_decode((string)file_get_contents('php://input'), true);
    $username = strtolower(trim((string)(is_array($input) ? ($input['username'] ?? '') : '')));
    if (!preg_match('/^[a-z0-9_.]{3,32}$/', $username)) {
        http_response_code(422);
        echo json_encode(['ok'=>false,'error'=>'invalid_username']);
        exit;
    }
    try {
        if (viondate_api_rate_limited('check-username', 8, 10)) {
            http_response_code(429);
            echo json_encode(['ok'=>false,'error'=>'too_many_requests']);
            exit;
        }
        $stmt = $pdo->prepare('SELECT 1 FROM users WHERE username=? LIMIT 1');
        $stmt->execute([$username]);
        echo json_encode(['ok'=>true,'available'=>!$stmt->fetchColumn()]);
    } catch (Throwable $e) {
        error_log('[Viondate] username availability: '.$e->getMessage());
        http_response_code(503);
        echo json_encode(['ok'=>false,'error'=>'username_check_unavailable']);
    }
    exit;
}
