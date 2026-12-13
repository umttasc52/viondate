<?php
declare(strict_types=1);
require_once __DIR__.'/../app/core/bootstrap.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    header('Allow: POST');
    exit('Bu işlem için POST isteği gerekli.');
}

csrf_validate();
if (!empty($_SESSION['admin_id'])) {
    audit_log('admin.logout');
}

$_SESSION = [];
if (ini_get('session.use_cookies')) {
    $params = session_get_cookie_params();
    setcookie(session_name(), '', [
        'expires' => time() - 42000,
        'path' => $params['path'],
        'domain' => $params['domain'],
        'secure' => $params['secure'],
        'httponly' => $params['httponly'],
        'samesite' => $params['samesite'] ?? 'Strict',
    ]);
}
session_destroy();
header('Location: ' . app_url('/admin/login.php'));
exit;
