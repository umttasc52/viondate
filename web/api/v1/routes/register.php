<?php
// Viondate API route: register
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

    try {
                if (viondate_api_rate_limited('register', 8, 10)) {
            http_response_code(429);
            echo json_encode(['ok'=>false,'error'=>'too_many_requests']);
            exit;
        }

        $pdo->beginTransaction();
        $check = $pdo->prepare('SELECT id FROM users WHERE email=? OR username=? LIMIT 1');
        $check->execute([$email, $username]);
        if ($check->fetch()) {
            $pdo->rollBack();
            http_response_code(202);
            echo json_encode(['ok'=>true,'status'=>'registration_received']);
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

        $verificationToken = bin2hex(random_bytes(32));
        $verification = $pdo->prepare('INSERT INTO email_verifications(user_id,token_hash,expires_at) VALUES(?,?,DATE_ADD(NOW(), INTERVAL 24 HOUR))');
        $verification->execute([$userId, hash('sha256', $verificationToken)]);
        $verificationId = (int)$pdo->lastInsertId();
        $pdo->commit();

        $verificationUrl = 'https://mobilprof.store/viondate/api/v1/?action=verify-email&token=' . rawurlencode($verificationToken);
        $subject = 'Viondate email verification';
        $body = "Welcome to Viondate!\n\nConfirm your email address using this one-time link:\n{$verificationUrl}\n\nThis link expires in 24 hours. If you did not create this account, ignore this email.";
        try {
            viondate_send_mail($config, $email, $subject, $body);
            $sent = $pdo->prepare('UPDATE email_verifications SET sent_at=NOW() WHERE id=? AND used_at IS NULL');
            $sent->execute([$verificationId]);
        } catch (Throwable $mailError) {
            error_log('[Viondate] registration verification email: '.$mailError->getMessage());
            // The account and unsent token remain committed. The user can sign in
            // and request another verification link; no transaction is held open.
        }
        http_response_code(202);
        echo json_encode(['ok'=>true,'status'=>'registration_received']);
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) $pdo->rollBack();
        error_log('[Viondate] registration: '.$e->getMessage());
        http_response_code(503);
        echo json_encode(['ok'=>false,'error'=>'registration_unavailable']);
    }
    exit;
}


