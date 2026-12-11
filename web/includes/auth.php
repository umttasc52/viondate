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

function site_css_version(): string {
    static $version = null;
    if ($version !== null) {
        return $version;
    }
    try {
        $pdo = auth_db();
        $pdo->exec("CREATE TABLE IF NOT EXISTS site_settings (
            setting_key VARCHAR(100) NOT NULL PRIMARY KEY,
            setting_value VARCHAR(255) NOT NULL,
            updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
        $pdo->exec("INSERT IGNORE INTO site_settings (setting_key, setting_value) VALUES ('css_version', '1')");
        $stmt = $pdo->query("SELECT setting_value FROM site_settings WHERE setting_key='css_version' LIMIT 1");
        $version = (string)($stmt->fetchColumn() ?: '1');
    } catch (Throwable $e) {
        error_log('AraçBaşı CSS version: ' . $e->getMessage());
        $version = '1';
    }
    return $version;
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
