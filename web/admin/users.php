<?php
declare(strict_types=1);
require_once __DIR__.'/../app/core/bootstrap.php';
require_role(['superadmin','support','moderator']);
require_once __DIR__.'/../app/core/layout.php';
require_once __DIR__.'/../app/core/profile_photo_storage.php';

$isSuperadmin = (string)($_SESSION['admin_role'] ?? '') === 'superadmin';
$userId = filter_input(INPUT_GET, 'id', FILTER_VALIDATE_INT) ?: 0;
$notice = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST' && ($_POST['action'] ?? '') === 'delete-user') {
    if (!$isSuperadmin) {
        http_response_code(403);
        exit('Kullanıcı silme yetkiniz yok. Bu işlem yalnızca süper yöneticiler tarafından yapılabilir.');
    }
    csrf_validate();
    $targetId = filter_input(INPUT_POST, 'user_id', FILTER_VALIDATE_INT) ?: 0;
    if ($targetId < 1) {
        http_response_code(400);
        exit('Geçersiz kullanıcı.');
    }

    $stagedPhotoDirs = [];
    try {
        $pdo->beginTransaction();
        $find = $pdo->prepare('SELECT id,username,email FROM users WHERE id=? LIMIT 1 FOR UPDATE');
        $find->execute([$targetId]);
        $target = $find->fetch();
        if (!$target) {
            $pdo->rollBack();
            header('Location: '.app_url('/admin/users.php?result=not-found'));
            exit;
        }

        // Bu tablolarda kullanıcı ilişkileri foreign key ile CASCADE tanımlı değil.
        $pdo->prepare('DELETE FROM matches WHERE user_one_id=? OR user_two_id=?')->execute([$targetId, $targetId]);
        $pdo->prepare('DELETE FROM reports WHERE reporter_user_id=? OR reported_user_id=?')->execute([$targetId, $targetId]);
        $pdo->prepare('DELETE FROM login_attempts WHERE identity_hash=?')->execute([hash('sha256', (string)$target['email'])]);

        $delete = $pdo->prepare('DELETE FROM users WHERE id=?');
        $delete->execute([$targetId]);
        if ($delete->rowCount() !== 1) {
            throw new RuntimeException('User deletion did not remove exactly one row');
        }

        audit_log('user.deleted', [
            'user_id' => $targetId,
            'username' => (string)$target['username'],
            'email_hash' => hash('sha256', (string)$target['email'])
        ]);
        $stagedPhotoDirs = viondate_stage_profile_photo_cleanup($targetId);
        $pdo->commit();
        viondate_finalize_profile_photo_cleanup($stagedPhotoDirs);
        header('Location: '.app_url('/admin/users.php?result=deleted'));
        exit;
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) $pdo->rollBack();
        viondate_restore_profile_photo_cleanup($stagedPhotoDirs);
        error_log('[Viondate] admin user deletion: '.$e->getMessage());
        http_response_code(500);
        exit('Kullanıcı silinemedi. Veritabanı kayıtları değiştirilmedi.');
    }
}

if (($_GET['result'] ?? '') === 'deleted') $notice = 'Kullanıcı ve ilişkili kayıtları silindi.';
elseif (($_GET['result'] ?? '') === 'not-found') $notice = 'Kullanıcı bulunamadı.';

admin_header('Kullanıcılar');

if ($userId > 0) {
    $q = $pdo->prepare('SELECT u.id,u.username,u.email,u.status,u.email_verified_at,u.created_at,
        p.first_name,p.last_name,p.birth_date,p.bio,p.avatar_url,p.profile_completed
        FROM users u LEFT JOIN user_profiles p ON p.user_id=u.id WHERE u.id=? LIMIT 1');
    $q->execute([$userId]);
    $user = $q->fetch();
    ?>
    <section class="panel">
        <p><a href="<?=e(app_url('/admin/users.php'))?>">← Kullanıcı listesine dön</a></p>
        <?php if (!$user): ?>
            <h2>Kullanıcı bulunamadı</h2>
        <?php else: ?>
            <h2>Kullanıcı bilgileri · #<?=(int)$user['id']?></h2>
            <div class="table-wrap"><table><tbody>
                <tr><th>Kullanıcı adı</th><td><?=e($user['username'])?></td></tr>
                <tr><th>Ad soyad</th><td><?=e(trim((string)($user['first_name'] ?? '').' '.(string)($user['last_name'] ?? '')))?></td></tr>
                <tr><th>E-posta</th><td><?=e($user['email'])?></td></tr>
                <tr><th>E-posta doğrulaması</th><td><?=!empty($user['email_verified_at'])?'Doğrulandı':'Doğrulanmadı'?></td></tr>
                <tr><th>Hesap durumu</th><td><?=e($user['status'])?></td></tr>
                <tr><th>Doğum tarihi</th><td><?=e($user['birth_date'] ?? '')?></td></tr>
                <tr><th>Profil tamamlandı</th><td><?=!empty($user['profile_completed'])?'Evet':'Hayır'?></td></tr>
                <tr><th>Biyografi</th><td><?=nl2br(e($user['bio'] ?? ''))?></td></tr>
                <tr><th>Kayıt tarihi</th><td><?=e($user['created_at'])?></td></tr>
            </tbody></table></div>
            <?php if ($isSuperadmin): ?>
                <div style="margin-top:24px;padding-top:20px;border-top:1px solid #39304d">
                    <h3 style="color:#e58b97">Tehlikeli işlem</h3>
                    <p>Bu kullanıcı kalıcı olarak silinir. Profil, oturum, eşleşme, doğrulama ve şikâyet kayıtları da temizlenir. Bu işlem geri alınamaz.</p>
                    <form method="post" action="<?=e(app_url('/admin/users.php?id='.(int)$user['id']))?>" onsubmit="return confirm('<?=e('Bu kullanıcıyı kalıcı olarak silmek istediğinizden emin misiniz? Bu işlem geri alınamaz.')?>');">
                        <input type="hidden" name="_csrf" value="<?=e(csrf_token())?>">
                        <input type="hidden" name="action" value="delete-user">
                        <input type="hidden" name="user_id" value="<?=(int)$user['id']?>">
                        <button type="submit" style="padding:12px 18px;border:0;border-radius:10px;background:#a93649;color:#fff;font-weight:700;cursor:pointer">Kullanıcıyı kalıcı olarak sil</button>
                    </form>
                </div>
            <?php endif; ?>
        <?php endif; ?>
    </section>
    <?php
} else {
    $rows=$pdo->query('SELECT id,username,email,status,created_at FROM users ORDER BY id DESC LIMIT 100')->fetchAll();
    ?>
    <section class="panel">
        <h2>Kullanıcı hesapları</h2>
        <p>Son 100 hesap. Kullanıcı bilgilerini açmak için satırdaki “Detay” bağlantısını kullan.</p>
        <?php if ($notice !== ''): ?><p role="status"><?=e($notice)?></p><?php endif; ?>
        <div class="table-wrap"><table><thead><tr><th>ID</th><th>Kullanıcı</th><th>E-posta</th><th>Durum</th><th>Kayıt</th><th>İşlem</th></tr></thead><tbody>
        <?php foreach($rows as $r): ?>
            <tr><td>#<?=(int)$r['id']?></td><td><?=e($r['username'])?></td><td><?=e($r['email'])?></td><td><?=e($r['status'])?></td><td><?=e($r['created_at'])?></td><td><a href="<?=e(app_url('/admin/users.php?id='.(int)$r['id']))?>">Detay / Bilgiler</a></td></tr>
        <?php endforeach; ?>
        <?php if(!$rows): ?><tr><td colspan="6" class="empty">Henüz kullanıcı yok.</td></tr><?php endif; ?>
        </tbody></table></div>
        <?php if (!$isSuperadmin): ?><p>Not: Kullanıcı silme işlemi yalnızca süper yönetici yetkisiyle kullanılabilir.</p><?php endif; ?>
    </section>
    <?php
}
admin_footer();
