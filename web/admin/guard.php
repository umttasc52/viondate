<?php
declare(strict_types=1);
require __DIR__ . '/../includes/auth.php';
$adminBase = rtrim(dirname(dirname(str_replace('\\\\', '/', (string)($_SERVER['SCRIPT_NAME'] ?? '/aracbasi/admin/index.php')))), '/');
if ($adminBase === '') {
    $adminBase = '/';
}
$adminUrl = rtrim($adminBase, '/') . '/admin';

if (empty($_SESSION['admin_id'])) {
    header('Location: ' . $adminUrl . '/login', true, 303);
    exit;
}
try {
    $stmt = auth_db()->prepare("SELECT name FROM admins WHERE id=:id AND status='active' LIMIT 1");
    $stmt->execute(['id'=>(int)$_SESSION['admin_id']]);
    $adminName = $stmt->fetchColumn();
    if (!$adminName) {
        unset($_SESSION['admin_id'], $_SESSION['admin_name']);
        session_regenerate_id(true);
        header('Location: ' . $adminUrl . '/login', true, 303);
        exit;
    }
    $_SESSION['admin_name'] = (string)$adminName;
} catch (Throwable $e) {
    error_log('AraçBaşı admin authorization: '.$e->getMessage());
    http_response_code(503);
    exit('Yönetici doğrulaması şu anda yapılamıyor.');
}
