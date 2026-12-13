<?php
// Viondate API route: check-email
if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'check-email') {
    header('Cache-Control: no-store');
    header('Pragma: no-cache');
    $input = json_decode((string)file_get_contents('php://input'), true);
    $email = strtolower(trim((string)(is_array($input) ? ($input['email'] ?? '') : '')));
    if (!filter_var($email, FILTER_VALIDATE_EMAIL) || strlen($email) > 190) {
        http_response_code(422);
        echo json_encode(['ok'=>false,'error'=>'invalid_email']);
        exit;
    }
    try {
        if (viondate_api_rate_limited('check-email', 8, 10)) {
            http_response_code(429);
            echo json_encode(['ok'=>false,'error'=>'too_many_requests']);
            exit;
        }
        // Do not disclose whether an address is already registered. The final
        // registration endpoint returns the same generic result for duplicates.
        echo json_encode(['ok'=>true,'available'=>true]);
    } catch (Throwable $e) {
        error_log('[Viondate] email availability: '.$e->getMessage());
        http_response_code(503);
        echo json_encode(['ok'=>false,'error'=>'email_check_unavailable']);
    }
    exit;
}
