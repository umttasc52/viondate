<?php
// Viondate API route: verify-email
if ($_SERVER['REQUEST_METHOD'] === 'GET' && $action === 'verify-email') {
    header('Cache-Control: no-store, private');
    header('Content-Type: text/html; charset=UTF-8');
    $token = strtolower(trim((string)($_GET['token'] ?? '')));
    $valid = false;
    if (preg_match('/^[a-f0-9]{64}$/', $token)) {
        $q = $pdo->prepare('SELECT id FROM email_verifications WHERE token_hash=? AND used_at IS NULL AND expires_at>NOW() LIMIT 1');
        $q->execute([hash('sha256', $token)]);
        $valid = (bool)$q->fetchColumn();
    }
    $heading = $valid ? 'Verify your email address' : 'This link is invalid or has expired';
    $message = $valid ? 'Tap the button below to verify the email address for your Viondate account.' : 'This link has already been used, is invalid, or has expired. You can request a new verification link from the app.';
    $safeHeading = htmlspecialchars($heading, ENT_QUOTES, 'UTF-8');
    $safeMessage = htmlspecialchars($message, ENT_QUOTES, 'UTF-8');
    $button = $valid ? '<form method="post" action="?action=verify-email"><input type="hidden" name="token" value="'.htmlspecialchars($token, ENT_QUOTES, 'UTF-8').'"><button style="width:100%;padding:16px;border:0;border-radius:14px;background:#c9a8ff;color:#211735;font-size:16px;font-weight:bold">Verify email</button></form>' : '';
    echo '<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>'.$safeHeading.'</title><body style="margin:0;min-height:100vh;display:grid;place-items:center;background:#090914;color:#fff;font-family:Arial,sans-serif"><main style="box-sizing:border-box;width:min(92%,460px);padding:36px 28px;border:1px solid #39304d;border-radius:24px;background:#171323;text-align:center"><div style="font-size:42px;color:#c7a4ff">♥</div><h1>'.$safeHeading.'</h1><p style="color:#c2b9d1;line-height:1.7">'.$safeMessage.'</p>'.$button.'<p style="color:#d8bdff;font-weight:bold">Viondate</p></main></body></html>';
    exit;
}

if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'verify-email') {
    header('Cache-Control: no-store, private');
    header('Content-Type: text/html; charset=UTF-8');
    $token = strtolower(trim((string)($_POST['token'] ?? '')));
    $success = false;
    if (preg_match('/^[a-f0-9]{64}$/', $token)) {
        try {
            $pdo->beginTransaction();
            $q = $pdo->prepare("SELECT id,user_id FROM email_verifications WHERE token_hash=? AND used_at IS NULL AND expires_at>NOW() ORDER BY id DESC LIMIT 1 FOR UPDATE");
            $q->execute([hash('sha256', $token)]);
            $verification = $q->fetch();
            if ($verification) {
                $userId = (int)$verification['user_id'];
                $pdo->prepare('UPDATE email_verifications SET used_at=NOW() WHERE id=?')->execute([(int)$verification['id']]);
                $pdo->prepare('UPDATE users SET email_verified_at=NOW() WHERE id=?')->execute([$userId]);
                $pdo->prepare("UPDATE user_onboarding_steps SET status='completed',completed_at=NOW() WHERE user_id=? AND step_key='email_verification'")->execute([$userId]);
                $pdo->prepare("UPDATE user_onboarding SET current_step=3 WHERE user_id=?")->execute([$userId]);
                $pdo->commit(); $success = true;
            } else { $pdo->rollBack(); }
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) $pdo->rollBack();
            error_log('[Viondate] email link verification: '.$e->getMessage());
        }
    }
    $heading = $success ? 'Email verified' : 'This link is invalid or has expired';
    $message = $success ? 'Your Viondate email address has been verified. You can return to the app and continue.' : 'This link has already been used, is invalid, or has expired. You can request a new verification link from the app.';
    $h = htmlspecialchars($heading, ENT_QUOTES, 'UTF-8'); $m = htmlspecialchars($message, ENT_QUOTES, 'UTF-8');
    echo '<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>'.$h.'</title><body style="margin:0;min-height:100vh;display:grid;place-items:center;background:#090914;color:#fff;font-family:Arial,sans-serif"><main style="box-sizing:border-box;width:min(92%,460px);padding:36px 28px;border:1px solid #39304d;border-radius:24px;background:#171323;text-align:center"><div style="font-size:42px;color:#c7a4ff">♥</div><h1>'.$h.'</h1><p style="color:#c2b9d1;line-height:1.7">'.$m.'</p><strong style="color:#d8bdff">Viondate</strong></main></body></html>';
    exit;
}

