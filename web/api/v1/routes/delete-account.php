<?php
// Viondate API route: delete-account
if ($_SERVER['REQUEST_METHOD'] === 'POST' && $action === 'delete-account') {
    header('Cache-Control: no-store');
    header('Pragma: no-cache');
    $authorization = (string)($_SERVER['HTTP_AUTHORIZATION'] ?? '');
    $input = json_decode((string)file_get_contents('php://input'), true);
    $password = is_array($input) ? (string)($input['password'] ?? '') : '';
    if (!preg_match('/^Bearer\\s+([a-f0-9]{64})$/i', $authorization, $matches) || $password === '' || strlen($password) > 200) {
        http_response_code(422);
        echo json_encode(['ok'=>false,'error'=>'invalid_request']);
        exit;
    }
    require_once __DIR__ . '/../../../app/core/profile_photo_storage.php';
    $stagedPhotoDirs = [];
    try {
        $tokenHash = hash('sha256', $matches[1]);
        $pdo->beginTransaction();
        $q = $pdo->prepare("SELECT u.id,u.email,u.password_hash FROM user_sessions s JOIN users u ON u.id=s.user_id
            WHERE s.token_hash=? AND s.revoked_at IS NULL AND s.expires_at>NOW() AND u.status='active'
            FOR UPDATE");
        $q->execute([$tokenHash]);
        $user = $q->fetch();
        if (!$user) {
            $pdo->rollBack();
            http_response_code(401);
            echo json_encode(['ok'=>false,'error'=>'session_expired']);
            exit;
        }
        if (!password_verify($password, (string)$user['password_hash'])) {
            $pdo->rollBack();
            http_response_code(403);
            echo json_encode(['ok'=>false,'error'=>'password_incorrect']);
            exit;
        }
        $userId = (int)$user['id'];
        // Remove relationship and moderation records that do not use cascading foreign keys.
        $pdo->prepare('DELETE FROM matches WHERE user_one_id=? OR user_two_id=?')->execute([$userId, $userId]);
        $pdo->prepare('DELETE FROM reports WHERE reporter_user_id=? OR reported_user_id=?')->execute([$userId, $userId]);
        // Remove the email-derived login throttling identifier as well.
        $pdo->prepare('DELETE FROM login_attempts WHERE identity_hash=?')->execute([hash('sha256', (string)$user['email'])]);
        // User-owned rows with ON DELETE CASCADE (profile, onboarding, consent, verification, sessions) are erased here.
        $deleteUser = $pdo->prepare('DELETE FROM users WHERE id=?');
        $deleteUser->execute([$userId]);
        if ($deleteUser->rowCount() !== 1) {
            throw new RuntimeException('Account deletion did not remove exactly one user');
        }
        $stagedPhotoDirs = viondate_stage_profile_photo_cleanup($userId);
        $pdo->commit();
        viondate_finalize_profile_photo_cleanup($stagedPhotoDirs);
        echo json_encode(['ok'=>true,'status'=>'account_deleted']);
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) $pdo->rollBack();
        viondate_restore_profile_photo_cleanup($stagedPhotoDirs);
        error_log('[Viondate] account deletion: '.$e->getMessage());
        http_response_code(503);
        echo json_encode(['ok'=>false,'error'=>'account_deletion_unavailable']);
    }
    exit;
}


/* Authenticated profile photo gallery: six fixed slots, owned by the session user. */
