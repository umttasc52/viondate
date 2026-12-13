<?php
// Viondate API route: resend-verification
if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'resend-verification') {
    header('Cache-Control: no-store');
    $authorization = (string)($_SERVER['HTTP_AUTHORIZATION'] ?? '');
    if (!preg_match('/^Bearer\\s+([a-f0-9]{64})$/i', $authorization, $matches)) { http_response_code(401); echo json_encode(['ok'=>false,'error'=>'unauthorized']); exit; }

    $lockName = null;
    $lockAcquired = false;
    $pendingId = null;
    try {
        $q = $pdo->prepare("SELECT u.id,u.email,u.email_verified_at FROM user_sessions s JOIN users u ON u.id=s.user_id WHERE s.token_hash=? AND s.revoked_at IS NULL AND s.expires_at>NOW() AND u.status='active' LIMIT 1");
        $q->execute([hash('sha256',$matches[1])]);
        $user = $q->fetch();
        if (!$user) { http_response_code(401); echo json_encode(['ok'=>false,'error'=>'session_expired']); exit; }
        if (!empty($user['email_verified_at'])) { echo json_encode(['ok'=>true,'status'=>'already_verified']); exit; }

        $userId = (int)$user['id'];
        $lockName = 'viondate-verify-' . $userId;
        $lock = $pdo->prepare('SELECT GET_LOCK(?, 5)');
        $lock->execute([$lockName]);
        $lockAcquired = (int)$lock->fetchColumn() === 1;
        if (!$lockAcquired) {
            http_response_code(503);
            echo json_encode(['ok'=>false,'error'=>'verification_email_unavailable']);
            exit;
        }

        $recent = $pdo->prepare('SELECT MAX(sent_at) FROM email_verifications WHERE user_id=?');
        $recent->execute([$userId]);
        $lastSentAt = $recent->fetchColumn();
        if ($lastSentAt !== false && $lastSentAt !== null
            && strtotime((string)$lastSentAt) > time() - 60) {
            http_response_code(429);
            echo json_encode(['ok'=>false,'error'=>'verification_resend_too_soon']);
            exit;
        }

        $newToken = bin2hex(random_bytes(32));
        $insert = $pdo->prepare('INSERT INTO email_verifications(user_id,token_hash,expires_at) VALUES(?,?,DATE_ADD(NOW(), INTERVAL 24 HOUR))');
        $insert->execute([$userId, hash('sha256',$newToken)]);
        $pendingId = (int)$pdo->lastInsertId();

        $url = 'https://mobilprof.store/viondate/api/v1/?action=verify-email&token=' . rawurlencode($newToken);
        viondate_send_mail($config, (string)$user['email'], 'Viondate email verification',
            "Confirm your Viondate email address using this one-time link:\n\n{$url}\n\nThis link expires in 24 hours.");

        $pdo->beginTransaction();
        $pdo->prepare('UPDATE email_verifications SET used_at=NOW() WHERE user_id=? AND id<>? AND used_at IS NULL')
            ->execute([$userId, $pendingId]);
        $pdo->prepare('UPDATE email_verifications SET sent_at=NOW() WHERE id=? AND used_at IS NULL')
            ->execute([$pendingId]);
        $pdo->commit();

        echo json_encode(['ok'=>true,'status'=>'verification_link_sent']);
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) $pdo->rollBack();
        if ($pendingId !== null) {
            try {
                $pdo->prepare('DELETE FROM email_verifications WHERE id=? AND sent_at IS NULL')->execute([$pendingId]);
            } catch (Throwable $cleanupError) {
                error_log('[Viondate] resend verification cleanup: '.$cleanupError->getMessage());
            }
        }
        error_log('[Viondate] resend verification: '.$e->getMessage());
        http_response_code(503);
        echo json_encode(['ok'=>false,'error'=>'verification_email_unavailable']);
    } finally {
        if ($lockAcquired && $lockName !== null) {
            try { $release = $pdo->prepare('SELECT RELEASE_LOCK(?)'); $release->execute([$lockName]); }
            catch (Throwable $releaseError) { error_log('[Viondate] verification lock release: '.$releaseError->getMessage()); }
        }
    }
    exit;
}

