<?php
declare(strict_types=1);

require_once __DIR__.'/../../app/core/bootstrap.php';
require_once __DIR__.'/../../app/core/mailer.php';
require_once __DIR__.'/../../app/core/api_rate_limit.php';

header('Content-Type: application/json; charset=utf-8');
header('Cache-Control: no-store, private');
header('X-Content-Type-Options: nosniff');

$action = (string)($_GET['action'] ?? $_POST['action'] ?? 'health');

viondate_api_cleanup_stale_attempts();

$routes = [
    'verify-email' => 'verify-email.php',
    'check-email' => 'check-email.php',
    'check-username' => 'check-username.php',
    'register' => 'register.php',
    'login' => 'login.php',
    'request-password-reset' => 'password-reset.php',
    'reset-password' => 'password-reset.php',
    'change-password' => 'change-password.php',
    'me' => 'me.php',
    'update-profile' => 'update-profile.php',
    'hobbies' => 'hobbies.php',
    'profile-location' => 'profile-location.php',
    'delete-account' => 'delete-account.php',
    'profile-photos' => 'profile-photos.php',
    'profile-photo' => 'profile-photo.php',
    'upload-profile-photo' => 'profile-photos.php',
    'delete-profile-photo' => 'delete-profile-photo.php',
    'logout' => 'logout.php',
    'agora-token' => 'agora-token.php',
    'match-next' => 'match-next.php',
    'match-action' => 'match-action.php',
    'match-queue' => 'match-queue.php',
    'health' => 'health.php',
    'resend-verification' => 'resend-verification.php',
    'legal' => 'legal.php',
];

if (!isset($routes[$action])) {
    http_response_code(404);
    echo json_encode(['ok'=>false,'error'=>'not_found']);
    exit;
}

require __DIR__.'/routes/'.$routes[$action];

http_response_code(404);
echo json_encode(['ok'=>false,'error'=>'not_found']);
