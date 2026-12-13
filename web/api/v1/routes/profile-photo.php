<?php
// Authenticated private profile photo delivery.
if ($_SERVER['REQUEST_METHOD'] === 'GET' && $action === 'profile-photo') {
    header('Cache-Control: no-store, private, max-age=0');
    header('Pragma: no-cache');
    header('X-Content-Type-Options: nosniff');
    $authorization = (string)($_SERVER['HTTP_AUTHORIZATION'] ?? '');
    if (!preg_match('/^Bearer\\s+([a-f0-9]{64})$/i', $authorization, $matches)) { http_response_code(401); exit; }
    $photoId = filter_var($_GET['photo_id'] ?? null, FILTER_VALIDATE_INT);
    if (!$photoId || $photoId < 1) { http_response_code(404); exit; }
    try {
        $q = $pdo->prepare("SELECT p.id,p.user_id,p.slot,p.storage_key
            FROM user_photos p JOIN user_sessions s ON s.user_id=p.user_id
            JOIN users u ON u.id=p.user_id
            WHERE p.id=? AND s.token_hash=? AND s.revoked_at IS NULL AND s.expires_at>NOW()
            AND u.status='active' LIMIT 1");
        $q->execute([$photoId, hash('sha256', $matches[1])]);
        $photo = $q->fetch();
        if (!$photo) { http_response_code(404); exit; }
        $base = dirname(__DIR__, 3);
        if (empty($photo['storage_key'])) { http_response_code(404); exit; }
        $path = $base.'/storage/profile-photos/'.(int)$photo['user_id'].'/'.basename((string)$photo['storage_key']);
        if (!is_file($path) || !is_readable($path)) { http_response_code(404); exit; }
        $size = filesize($path);
        if (!$size || $size > 5*1024*1024) { http_response_code(404); exit; }
        header_remove('Content-Type');
        header('Content-Type: image/webp');
        header('Content-Length: '.$size);
        header('Content-Disposition: inline; filename="profile-photo.webp"');
        readfile($path);
    } catch (Throwable $e) {
        error_log('[Viondate] private photo delivery: '.$e->getMessage());
        http_response_code(503);
    }
    exit;
}
