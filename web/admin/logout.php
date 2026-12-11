<?php
declare(strict_types=1);
require __DIR__ . '/../includes/auth.php';
if ($_SERVER['REQUEST_METHOD'] !== 'POST' || !auth_verify_csrf()) { http_response_code(405); exit('Geçersiz istek.'); }
unset($_SESSION['admin_id'], $_SESSION['admin_name'], $_SESSION['csrf_token']);
session_regenerate_id(true);
header('Location: /admin/login', true, 303);
exit;
