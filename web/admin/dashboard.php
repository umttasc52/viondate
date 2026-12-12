<?php
declare(strict_types=1);
require_once __DIR__.'/../app/core/bootstrap.php';
require_admin();
require_once __DIR__.'/../app/core/layout.php';
$s=[
 'admins'=>(int)$pdo->query('SELECT COUNT(*) FROM admin_users')->fetchColumn(),
 'users'=>(int)$pdo->query('SELECT COUNT(*) FROM users')->fetchColumn(),
 'reports'=>(int)$pdo->query("SELECT COUNT(*) FROM reports WHERE status='open'")->fetchColumn(),
 'matches'=>(int)$pdo->query('SELECT COUNT(*) FROM matches')->fetchColumn()
];
admin_header('Genel Bakış');
?>
<section class="welcome">
 <div><span class="eyebrow">VIONDATE / CONTROL CENTER</span><h2>Her şey kontrol altında.</h2><p>Topluluğunu, etkileşimleri ve güvenliği tek bir merkezden yönet.</p></div>
 <span class="pill">● Sistem paneli</span>
</section>
<section class="stats">
 <?php foreach(['users'=>'Toplam kullanıcı','reports'=>'Açık şikâyet','matches'=>'Toplam eşleşme','admins'=>'Yönetici hesabı'] as $k=>$v): ?>
 <article class="stat"><span><?=e($v)?></span><strong><?=number_format($s[$k])?></strong><small>Veritabanından canlı toplam</small></article>
 <?php endforeach; ?>
</section>
<section class="panel">
 <h3>Hızlı erişim</h3><p>En sık kullanılan yönetim alanlarına doğrudan geç.</p>
 <div class="quick-actions">
 <a href="<?=e(app_url('/admin/users.php'))?>"><span>♙</span><strong>Kullanıcıları yönet</strong><small>Üye listesini görüntüle</small><b>→</b></a>
 <a href="<?=e(app_url('/admin/reports.php'))?>"><span>⚑</span><strong>Şikâyetleri incele</strong><small>Güvenlik bildirimlerine bak</small><b>→</b></a>
 <?php if(($_SESSION['admin_role']??'')==='superadmin'): ?><a href="<?=e(app_url('/admin/settings.php'))?>"><span>⚙</span><strong>Uygulama ayarları</strong><small>Sistem ayarlarını görüntüle</small><b>→</b></a><?php endif; ?>
 </div>
</section>
<section class="panel">
 <div class="section-title"><div><span class="eyebrow">GÜVENLİK</span><h3>Koruma katmanları</h3></div><span class="security-state">● Etkin</span></div>
 <ul><li>Parolalar güvenli parola hash'i ile saklanır.</li><li>Veritabanı sorguları PDO prepared statements kullanır.</li><li>Formlarda CSRF doğrulaması uygulanır.</li><li>Oturum çerezleri HttpOnly ve SameSite=Strict kullanır.</li><li>Başarısız giriş denemeleri sınırlandırılır.</li><li>Yönetici işlemleri denetim kayıtlarına yazılır.</li></ul>
</section>
<?php if(($_GET['setup']??'')==='complete'): ?>
<div class="success">İlk yönetici oluşturuldu. <?=($_GET['removed']??'0')==='1'?'Kurulum dosyası sunucudan silindi.':'Kurulum dosyası silinemedi; GitHub main dalından web/admin/setup.php dosyasını da silin.'?></div>
<?php endif; admin_footer(); ?>
