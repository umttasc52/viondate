<?php
declare(strict_types=1);
require __DIR__ . '/../includes/auth.php';

$pdo = auth_db();
$pdo->exec("CREATE TABLE IF NOT EXISTS admins (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(190) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    status ENUM('active','blocked') NOT NULL DEFAULT 'active',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_admins_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");

$adminCount = (int)$pdo->query('SELECT COUNT(*) FROM admins')->fetchColumn();
if ($adminCount > 0) {
    http_response_code(404);
    exit('İlk yönetici zaten oluşturulmuş. Kurulum kapalı.');
}

$error = '';
$name = '';
$email = '';
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $lock = (int)$pdo->query("SELECT GET_LOCK('aracbasi_first_admin_setup', 10)")->fetchColumn();
    if ($lock !== 1) {
        $error = 'Kurulum şu anda kilitli. Biraz sonra tekrar deneyin.';
    } elseif (!auth_verify_csrf()) {
        $error = 'Oturum doğrulaması başarısız. Sayfayı yenileyin.';
    } else {
        $name = trim((string)($_POST['name'] ?? ''));
        $email = mb_strtolower(trim((string)($_POST['email'] ?? '')), 'UTF-8');
        $password = (string)($_POST['password'] ?? '');
        $confirm = (string)($_POST['password_confirm'] ?? '');
        try {
            $adminCount = (int)$pdo->query('SELECT COUNT(*) FROM admins')->fetchColumn();
            if ($adminCount > 0) {
                $error = 'İlk yönetici daha önce oluşturulmuş. Kurulum kapalı.';
            } elseif (mb_strlen($name, 'UTF-8') < 2 || mb_strlen($name, 'UTF-8') > 100) {
                $error = 'Ad soyad 2-100 karakter arasında olmalı.';
            } elseif (!filter_var($email, FILTER_VALIDATE_EMAIL) || strlen($email) > 190) {
                $error = 'Geçerli bir e-posta adresi girin.';
            } elseif (strlen($password) < 12 || strlen($password) > 200) {
                $error = 'Yönetici şifresi en az 12 karakter olmalı.';
            } elseif ($password !== $confirm) {
                $error = 'Şifreler eşleşmiyor.';
            } else {
                $stmt = $pdo->prepare('INSERT INTO admins (name,email,password_hash) VALUES (:name,:email,:hash)');
                $stmt->execute(['name'=>$name,'email'=>$email,'hash'=>password_hash($password,PASSWORD_DEFAULT)]);
                $pdo->query("SELECT RELEASE_LOCK('aracbasi_first_admin_setup')");
                // Remove one-time installer and obsolete role migration. Database check remains the fallback lock.
                @unlink(__FILE__);
                @unlink(__DIR__ . '/../database/admin-migration.sql');
                header('Location: ./login?created=1', true, 303);
                exit;
            }
        } catch (Throwable $e) {
            error_log('AraçBaşı first admin setup: '.$e->getMessage());
            $error = 'Yönetici oluşturulamadı. Veritabanı bağlantısını kontrol edin.';
        }
    }
    $pdo->query("SELECT RELEASE_LOCK('aracbasi_first_admin_setup')");
}
?>
<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>İlk Yönetici Kurulumu — AraçBaşı</title><link rel="stylesheet" href="../assets/css/base.css?v=<?=rawurlencode(site_css_version())?>">
<link rel="stylesheet" href="../assets/css/auth.css?v=<?=rawurlencode(site_css_version())?>">
<link rel="stylesheet" href="../assets/css/navigation.css?v=<?=rawurlencode(site_css_version())?>"></head><body class="auth-page">
<header class="auth-header"><a class="brand" href="../index.php"><span class="brand-mark">A</span><span>Araç<span class="brand-accent">Başı</span></span></a></header>
<main class="auth-main"><section class="auth-card"><span class="section-kicker">TEK SEFERLİK KURULUM</span><h1>İlk yöneticiyi oluştur</h1><p class="auth-intro">Bu ekran yalnızca ilk yönetici oluşturulana kadar kullanılabilir. İşlemden sonra kurulum dosyası otomatik silinir.</p>
<?php if($error!==''):?><div class="auth-alert" role="alert"><?=htmlspecialchars($error,ENT_QUOTES,'UTF-8')?></div><?php endif;?>
<form method="post" class="auth-form"><input type="hidden" name="csrf_token" value="<?=htmlspecialchars(auth_csrf_token(),ENT_QUOTES,'UTF-8')?>"><label>Ad soyad<input name="name" maxlength="100" required value="<?=htmlspecialchars($name,ENT_QUOTES,'UTF-8')?>"></label><label>Yönetici e-postası<input type="email" name="email" maxlength="190" autocomplete="email" required value="<?=htmlspecialchars($email,ENT_QUOTES,'UTF-8')?>"></label><label>Güçlü şifre<input type="password" name="password" minlength="12" maxlength="200" autocomplete="new-password" required></label><label>Şifre tekrar<input type="password" name="password_confirm" minlength="12" maxlength="200" autocomplete="new-password" required></label><button class="auth-submit" type="submit">İlk yöneticiyi oluştur</button></form></section></main></body></html>
