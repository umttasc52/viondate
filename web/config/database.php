<?php
declare(strict_types=1);

/**
 * AracBasi database connection.
 * Put the real credentials in a private PHP file OUTSIDE the public web root.
 *
 * Default private file:
 *   <account-home>/aracbasi-private/db.php
 *
 * That file must return:
 *   ['host' => 'localhost', 'database' => '...', 'username' => '...', 'password' => '...']
 *
 * You can override its location with ARACBASI_PRIVATE_CONFIG.
 */
$privateConfig = getenv('ARACBASI_PRIVATE_CONFIG');
if (!$privateConfig) {
    $privateConfig = dirname(__DIR__, 3) . '/aracbasi-private/db.php';
}

if (!is_file($privateConfig) || !is_readable($privateConfig)) {
    throw new RuntimeException('AracBasi database credentials are not configured.');
}

$db = require $privateConfig;
foreach (['host', 'database', 'username', 'password'] as $key) {
    if (!isset($db[$key]) || !is_string($db[$key])) {
        throw new RuntimeException('Invalid AracBasi database configuration.');
    }
}

$port = isset($db['port']) ? (int) $db['port'] : 3306;
$dsn = sprintf('mysql:host=%s;port=%d;dbname=%s;charset=utf8mb4', $db['host'], $port, $db['database']);

return new PDO($dsn, $db['username'], $db['password'], [
    PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
    PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
    PDO::ATTR_EMULATE_PREPARES => false,
]);
