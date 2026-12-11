<?php
declare(strict_types=1);

if (session_status() !== PHP_SESSION_ACTIVE) {
    $secure = (!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off');
    session_name('aracbasi_session');
    session_set_cookie_params([
        'lifetime' => 0,
        'path' => '/',
        'secure' => $secure,
        'httponly' => true,
        'samesite' => 'Lax',
    ]);
    session_start();
}

function auth_db(): PDO {
    static $pdo = null;
    if (!$pdo instanceof PDO) {
        $pdo = require __DIR__ . '/../config/database.php';
    }
    return $pdo;
}

function auth_csrf_token(): string {
    if (empty($_SESSION['csrf_token'])) {
        $_SESSION['csrf_token'] = bin2hex(random_bytes(32));
    }
    return $_SESSION['csrf_token'];
}

function auth_verify_csrf(): bool {
    $sent = $_POST['csrf_token'] ?? '';
    return is_string($sent) && isset($_SESSION['csrf_token']) &&
        hash_equals($_SESSION['csrf_token'], $sent);
}

function auth_redirect(string $path): never {
    header('Location: ' . $path, true, 303);
    exit;
}

function auth_current_user(): ?array {
    return isset($_SESSION['user']) && is_array($_SESSION['user']) ? $_SESSION['user'] : null;
}

function auth_require_guest(): void {
    if (auth_current_user() !== null) {
        auth_redirect('hesabim.php');
    }
}

function auth_require_user(): array {
    $user = auth_current_user();
    if ($user === null) {
        auth_redirect('giris.php');
    }
    return $user;
}
