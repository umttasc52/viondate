<?php
declare(strict_types=1);
require_once __DIR__.'/../../app/core/bootstrap.php';
require_once __DIR__.'/../../app/core/mailer.php';
header('Content-Type: application/json; charset=utf-8');
header('Cache-Control: public, max-age=300');
header('X-Content-Type-Options: nosniff');

$action = (string)($_GET['action'] ?? $_POST['action'] ?? 'health');

if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'register') {
    header('Cache-Control: no-store');
    header('Pragma: no-cache');
    $input = json_decode((string)file_get_contents('php://input'), true);
    if (!is_array($input)) {
        http_response_code(400);
        echo json_encode(['ok'=>false,'error'=>'invalid_request']);
        exit;
    }

    $username = strtolower(trim((string)($input['username'] ?? '')));
    $firstName = trim((string)($input['first_name'] ?? ''));
    $lastName = trim((string)($input['last_name'] ?? ''));
    $email = strtolower(trim((string)($input['email'] ?? '')));
    $password = (string)($input['password'] ?? '');
    $birthDate = trim((string)($input['birth_date'] ?? ''));
    $bio = trim((string)($input['bio'] ?? ''));
    $accepted = ($input['accepted_terms'] ?? false) === true;

    if (!preg_match('/^[a-z0-9_.]{3,32}$/', $username)
        || mb_strlen($firstName) < 2 || mb_strlen($firstName) > 80
        || mb_strlen($lastName) < 2 || mb_strlen($lastName) > 80
        || !filter_var($email, FILTER_VALIDATE_EMAIL) || strlen($email) > 190
        || strlen($password) < 8 || strlen($password) > 200
        || !$accepted || mb_strlen($bio) > 300) {
        http_response_code(422);
        echo json_encode(['ok'=>false,'error'=>'validation_failed']);
        exit;
    }

    $date = DateTimeImmutable::createFromFormat('!Y-m-d', $birthDate);
    $dateErrors = DateTimeImmutable::getLastErrors();
    $isValidDate = $date && (!$dateErrors || (!$dateErrors['warning_count'] && !$dateErrors['error_count']))
        && $date->format('Y-m-d') === $birthDate;
    $today = new DateTimeImmutable('today');
    if (!$isValidDate || $date > $today->modify('-18 years')) {
        http_response_code(422);
        echo json_encode(['ok'=>false,'error'=>'age_restriction']);
        exit;
    }

    $mailFrom = trim((string)($config['app']['mail_from'] ?? ''));
    $smtpUser = trim((string)($config['app']['smtp_username'] ?? ''));
    $smtpPass = (string)($config['app']['smtp_password'] ?? '');
    if ($mailFrom !== 'support@mobilprof.store' || $smtpUser !== $mailFrom || $smtpPass === '') {
        http_response_code(503);
        echo json_encode(['ok'=>false,'error'=>'registration_email_not_configured']);
        exit;
    }

    $requestIp = hash_hmac('sha256', (string)($_SERVER['REMOTE_ADDR'] ?? 'unknown'), (string)($_SERVER['HTTP_HOST'] ?? 'viondate'));
    try {
        $limit = $pdo->prepare('SELECT COUNT(*) FROM login_attempts WHERE ip_hash=? AND attempted_at >= DATE_SUB(NOW(), INTERVAL 10 MINUTE)');
        $limit->execute([$requestIp]);
        if ((int)$limit->fetchColumn() >= 8) {
            http_response_code(429);
            echo json_encode(['ok'=>false,'error'=>'too_many_requests']);
            exit;
        }
        $pdo->prepare('INSERT INTO login_attempts(ip_hash,identity_hash,success,attempted_at) VALUES(?,?,0,NOW())')
            ->execute([$requestIp, hash('sha256', $email)]);

        $pdo->beginTransaction();
        $check = $pdo->prepare('SELECT id FROM users WHERE email=? OR username=? LIMIT 1');
        $check->execute([$email, $username]);
        if ($check->fetch()) {
            $pdo->rollBack();
            http_response_code(409);
            echo json_encode(['ok'=>false,'error'=>'account_already_exists']);
            exit;
        }

        $insert = $pdo->prepare("INSERT INTO users(username,email,password_hash,status,created_at) VALUES(?,?,?,'active',NOW())");
        $insert->execute([$username, $email, password_hash($password, PASSWORD_DEFAULT)]);
        $userId = (int)$pdo->lastInsertId();

        $profile = $pdo->prepare('INSERT INTO user_profiles(user_id,first_name,last_name,birth_date,bio,profile_completed) VALUES(?,?,?,?,?,0)');
        $profile->execute([$userId, $firstName, $lastName, $birthDate, $bio !== '' ? $bio : null]);

        $consent = $pdo->prepare('INSERT INTO user_consents(user_id,consent_type,document_version,accepted_at) VALUES(?,?,?,NOW())');
        $consent->execute([$userId, 'terms', 'current']);
        $consent->execute([$userId, 'privacy', 'current']);

        $onboarding = $pdo->prepare("INSERT INTO user_onboarding(user_id,current_step,status) VALUES(?,2,'in_progress')");
        $onboarding->execute([$userId]);
        $step = $pdo->prepare("INSERT INTO user_onboarding_steps(user_id,step_key,status,completed_at) VALUES(?,?,?,?)");
        $step->execute([$userId, 'account', 'completed', date('Y-m-d H:i:s')]);
        $step->execute([$userId, 'email_verification', 'in_progress', null]);
        foreach (['photos','basic_info','identity','goals','profile','lifestyle','preferences','preview'] as $key) {
            $step->execute([$userId, $key, 'pending', null]);
        }

        $code = (string)random_int(100000, 999999);
        $verification = $pdo->prepare('INSERT INTO email_verifications(user_id,token_hash,expires_at) VALUES(?,?,DATE_ADD(NOW(), INTERVAL 15 MINUTE))');
        $verification->execute([$userId, hash('sha256', $code)]);

        $subject = 'Viondate email verification';
        $body = "Your Viondate verification code is: {$code}\n\nThis code expires in 15 minutes. If you did not create this account, ignore this email.";
        $headers = "From: {$mailFrom}\r\nContent-Type: text/plain; charset=UTF-8";
        viondate_send_mail($config, $email, $subject, $body);
        $pdo->commit();
        http_response_code(201);
        echo json_encode(['ok'=>true,'status'=>'verification_required','message'=>'verification_code_sent']);
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) $pdo->rollBack();
        error_log('[Viondate] registration: '.$e->getMessage());
        http_response_code(503);
        echo json_encode(['ok'=>false,'error'=>'registration_unavailable']);
    }
    exit;
}


if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'login') {
    header('Cache-Control: no-store');
    $input = json_decode((string)file_get_contents('php://input'), true);
    $email = strtolower(trim((string)($input['email'] ?? '')));
    $password = (string)($input['password'] ?? '');
    if (!filter_var($email, FILTER_VALIDATE_EMAIL) || $password === '' || strlen($password) > 200) {
        http_response_code(422); echo json_encode(['ok'=>false,'error'=>'invalid_request']); exit;
    }
    $ip = ip_hash(); $identityHash = hash('sha256', $email);
    try {
        $limit = $pdo->prepare("SELECT COUNT(*) FROM login_attempts WHERE (ip_hash=? OR identity_hash=?) AND attempted_at >= DATE_SUB(NOW(), INTERVAL 15 MINUTE)");
        $limit->execute([$ip, $identityHash]);
        if ((int)$limit->fetchColumn() >= 10) {
            http_response_code(429); echo json_encode(['ok'=>false,'error'=>'too_many_requests']); exit;
        }
        $q = $pdo->prepare("SELECT id,username,email,password_hash,email_verified_at,status FROM users WHERE email=? LIMIT 1");
        $q->execute([$email]); $user = $q->fetch();
        $valid = $user && password_verify($password, (string)$user['password_hash']);
        $pdo->prepare('INSERT INTO login_attempts(ip_hash,identity_hash,success,attempted_at) VALUES(?,?,?,NOW())')
            ->execute([$ip, $identityHash, $valid ? 1 : 0]);
        if (!$valid) { http_response_code(401); echo json_encode(['ok'=>false,'error'=>'invalid_credentials']); exit; }
        if ((string)$user['status'] !== 'active') { http_response_code(403); echo json_encode(['ok'=>false,'error'=>'account_unavailable']); exit; }
        if (empty($user['email_verified_at'])) { http_response_code(403); echo json_encode(['ok'=>false,'error'=>'email_not_verified']); exit; }
        $token = bin2hex(random_bytes(32));
        $session = $pdo->prepare("INSERT INTO user_sessions(user_id,token_hash,expires_at,created_at) VALUES(?,?,DATE_ADD(NOW(), INTERVAL 30 DAY),NOW())");
        $session->execute([(int)$user['id'], hash('sha256', $token)]);
        $profileQuery = $pdo->prepare('SELECT first_name,last_name,bio,profile_completed FROM user_profiles WHERE user_id=? LIMIT 1');
        $profileQuery->execute([(int)$user['id']]); $profile = $profileQuery->fetch() ?: [];
        echo json_encode(['ok'=>true,'token'=>$token,'expires_in'=>2592000,'user'=>[
            'id'=>(int)$user['id'],'username'=>(string)$user['username'],'email'=>(string)$user['email'],
            'first_name'=>(string)($profile['first_name'] ?? ''),'last_name'=>(string)($profile['last_name'] ?? ''),
            'bio'=>(string)($profile['bio'] ?? ''),'profile_completed'=>(bool)($profile['profile_completed'] ?? false)
        ]], JSON_UNESCAPED_UNICODE);
    } catch (Throwable $e) {
        error_log('[Viondate] login: '.$e->getMessage());
        http_response_code(503); echo json_encode(['ok'=>false,'error'=>'login_unavailable']);
    }
    exit;
}

if ($_SERVER['REQUEST_METHOD'] === 'GET' && $action === 'me') {
    header('Cache-Control: no-store');
    $authorization = (string)($_SERVER['HTTP_AUTHORIZATION'] ?? '');
    if (!preg_match('/^Bearer\s+([a-f0-9]{64})$/i', $authorization, $matches)) {
        http_response_code(401); echo json_encode(['ok'=>false,'error'=>'unauthorized']); exit;
    }
    try {
        $hash = hash('sha256', $matches[1]);
        $q = $pdo->prepare("SELECT u.id,u.username,u.email,p.first_name,p.last_name,p.bio,p.profile_completed
            FROM user_sessions s JOIN users u ON u.id=s.user_id
            LEFT JOIN user_profiles p ON p.user_id=u.id
            WHERE s.token_hash=? AND s.revoked_at IS NULL AND s.expires_at>NOW() AND u.status='active' AND u.email_verified_at IS NOT NULL LIMIT 1");
        $q->execute([$hash]); $user = $q->fetch();
        if (!$user) { http_response_code(401); echo json_encode(['ok'=>false,'error'=>'session_expired']); exit; }
        $pdo->prepare('UPDATE user_sessions SET last_used_at=NOW() WHERE token_hash=?')->execute([$hash]);
        $user['id']=(int)$user['id']; $user['profile_completed']=(bool)$user['profile_completed'];
        echo json_encode(['ok'=>true,'user'=>$user], JSON_UNESCAPED_UNICODE);
    } catch (Throwable $e) {
        error_log('[Viondate] current user: '.$e->getMessage());
        http_response_code(503); echo json_encode(['ok'=>false,'error'=>'session_unavailable']);
    }
    exit;
}

if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'logout') {
    header('Cache-Control: no-store');
    $authorization = (string)($_SERVER['HTTP_AUTHORIZATION'] ?? '');
    if (preg_match('/^Bearer\s+([a-f0-9]{64})$/i', $authorization, $matches)) {
        try {
            $pdo->prepare('UPDATE user_sessions SET revoked_at=NOW() WHERE token_hash=? AND revoked_at IS NULL')
                ->execute([hash('sha256', $matches[1])]);
        } catch (Throwable $e) {
            error_log('[Viondate] logout: '.$e->getMessage());
            http_response_code(503); echo json_encode(['ok'=>false,'error'=>'logout_unavailable']); exit;
        }
    }
    echo json_encode(['ok'=>true]); exit;
}

if ($action === 'health' && $_SERVER['REQUEST_METHOD'] === 'GET') {
    echo json_encode(['ok'=>true,'service'=>'viondate-api','version'=>'1.0.0'], JSON_UNESCAPED_UNICODE);
    exit;
}

if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'verify-email') {
    header('Cache-Control: no-store');
    $input = json_decode((string)file_get_contents('php://input'), true);
    $email = strtolower(trim((string)($input['email'] ?? '')));
    $code = trim((string)($input['code'] ?? ''));
    if (!filter_var($email, FILTER_VALIDATE_EMAIL) || !preg_match('/^[0-9]{6}$/', $code)) {
        http_response_code(422);
        echo json_encode(['ok'=>false,'error'=>'invalid_verification']);
        exit;
    }
    try {
        $pdo->beginTransaction();
        $q = $pdo->prepare("SELECT ev.id,ev.user_id FROM email_verifications ev JOIN users u ON u.id=ev.user_id WHERE u.email=? AND ev.token_hash=? AND ev.used_at IS NULL AND ev.expires_at>NOW() ORDER BY ev.id DESC LIMIT 1 FOR UPDATE");
        $q->execute([$email, hash('sha256', $code)]);
        $verification = $q->fetch();
        if (!$verification) {
            $pdo->rollBack();
            http_response_code(400);
            echo json_encode(['ok'=>false,'error'=>'verification_code_invalid_or_expired']);
            exit;
        }
        $userId = (int)$verification['user_id'];
        $pdo->prepare('UPDATE email_verifications SET used_at=NOW() WHERE id=?')->execute([(int)$verification['id']]);
        $pdo->prepare('UPDATE users SET email_verified_at=NOW() WHERE id=?')->execute([$userId]);
        $pdo->prepare("UPDATE user_onboarding_steps SET status='completed',completed_at=NOW() WHERE user_id=? AND step_key='email_verification'")->execute([$userId]);
        $pdo->prepare("UPDATE user_onboarding SET current_step=3 WHERE user_id=?")->execute([$userId]);
        $pdo->commit();
        echo json_encode(['ok'=>true,'status'=>'email_verified','next_step'=>'photos']);
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) $pdo->rollBack();
        error_log('[Viondate] email verification: '.$e->getMessage());
        http_response_code(503);
        echo json_encode(['ok'=>false,'error'=>'verification_unavailable']);
    }
    exit;
}

if ($_SERVER['REQUEST_METHOD'] === 'GET' && $action === 'legal') {
    try {
        $q = $pdo->query("SELECT setting_key,setting_value FROM app_settings WHERE setting_key IN ('terms_url','privacy_url')");
        $links = ['terms_url'=>'','privacy_url'=>''];
        foreach ($q->fetchAll() as $row) {
            $key = (string)$row['setting_key'];
            $value = trim((string)$row['setting_value']);
            if (isset($links[$key]) && filter_var($value, FILTER_VALIDATE_URL) && strtolower((string)parse_url($value, PHP_URL_SCHEME)) === 'https') {
                $links[$key] = $value;
            }
        }
        echo json_encode(['ok'=>true,'terms_url'=>$links['terms_url'],'privacy_url'=>$links['privacy_url']], JSON_UNESCAPED_UNICODE|JSON_UNESCAPED_SLASHES);
    } catch (Throwable $e) {
        error_log('[Viondate] legal links API: '.$e->getMessage());
        http_response_code(503);
        echo json_encode(['ok'=>false,'error'=>'legal_links_unavailable']);
    }
    exit;
}
if ($_SERVER['REQUEST_METHOD'] === 'GET' && $action === 'languages') {
    try {
        $rows = $pdo->query('SELECT language_code,language_name,native_name,is_default FROM app_languages WHERE is_active=1 ORDER BY is_default DESC,language_name')->fetchAll();
        echo json_encode(['ok'=>true,'default'=>'en','languages'=>$rows], JSON_UNESCAPED_UNICODE);
    } catch (Throwable $e) {
        error_log('[Viondate] languages API: '.$e->getMessage());
        http_response_code(503);
        echo json_encode(['ok'=>false,'error'=>'languages_unavailable']);
    }
    exit;
}
if ($_SERVER['REQUEST_METHOD'] === 'GET' && $action === 'translations') {
    $code = strtolower(trim((string)($_GET['lang'] ?? 'en')));
    if (!preg_match('/^[a-z]{2,3}(?:-[a-z0-9]{2,8})*$/', $code)) {
        http_response_code(400); echo json_encode(['ok'=>false,'error'=>'invalid_language']); exit;
    }
    try {
        $q = $pdo->prepare('SELECT id FROM app_languages WHERE language_code=? AND is_active=1 LIMIT 1');
        $q->execute([$code]); $languageId = $q->fetchColumn();
        if (!$languageId) { http_response_code(404); echo json_encode(['ok'=>false,'error'=>'language_not_found']); exit; }
        $q = $pdo->prepare('SELECT translation_key,translation_value FROM app_translations WHERE language_id=? ORDER BY translation_key');
        $q->execute([(int)$languageId]);
        $translations = [];
        foreach ($q->fetchAll() as $row) $translations[$row['translation_key']] = $row['translation_value'];
        echo json_encode(['ok'=>true,'language'=>$code,'fallback'=>'en','translations'=>$translations], JSON_UNESCAPED_UNICODE|JSON_UNESCAPED_SLASHES);
    } catch (Throwable $e) {
        error_log('[Viondate] translations API: '.$e->getMessage());
        http_response_code(503); echo json_encode(['ok'=>false,'error'=>'translations_unavailable']);
    }
    exit;
}
http_response_code(404);
echo json_encode(['ok'=>false,'error'=>'not_found']);
