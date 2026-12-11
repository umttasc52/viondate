<?php
declare(strict_types=1);

header('Content-Type: application/json; charset=utf-8');
header('Cache-Control: no-store');

try {
    $pdo = require __DIR__ . '/../config/database.php';
    $pdo->query('SELECT 1');
    http_response_code(200);
    echo json_encode([
        'ok' => true,
        'service' => 'aracbasi-api',
        'database' => 'connected',
    ], JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
} catch (Throwable $e) {
    http_response_code(503);
    error_log('AracBasi health check failed: ' . $e->getMessage());
    echo json_encode([
        'ok' => false,
        'service' => 'aracbasi-api',
        'database' => 'unavailable',
    ], JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
}
