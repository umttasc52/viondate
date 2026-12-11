<?php
declare(strict_types=1);
require __DIR__ . '/../includes/auth.php';

$pdo = auth_db();
$adminBase = rtrim(dirname(dirname(str_replace('\\\\', '/', (string)($_SERVER['SCRIPT_NAME'] ?? '/aracbasi/admin/login.php')))), '/');
$adminUrl = rtrim($adminBase, '/') . '/admin';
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

if (!empty($_SESSION['admin_id'])) {
    $check = $pdo->prepare("SELECT id FROM admins WHERE id=:id AND status='active' LIMIT 1");
    $check->execute(['id'=>(int)$_SESSION['admin_id']]);
    if ($check->fetchColumn()) {
        header('Location: ' . $adminUrl, true, 303);
        exit;
    }
    unset($_SESSION['admin_id'], $_SESSION['admin_name']);
}
$error = '';
$email = '';
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $email = mb_strtolower(trim((string)($_POST['email'] ?? '')), 'UTF-8');
    $password = (string)($_POST['password'] ?? '');
    if (!auth_verify_csrf()) {
        $error = 'Oturum doğrulaması başarısız. Yenileyip tekrar deneyin.';
    } elseif (!filter_var($email, FILTER_VALIDATE_EMAIL) || $password === '') {
        $error = 'E-posta ve şifrenizi kontrol edin.';
    } else {
        try {
            $stmt = $pdo->prepare("SELECT id,name,email,password_hash,status FROM admins WHERE email=:email LIMIT 1");
            $stmt->execute(['email'=>$email]);
            $admin = $stmt->fetch();
            if (!$admin || $admin['status'] !== 'active' || !password_verify($password,$admin['password_hash'])) {
                $error = 'Yönetici bilgileri hatalı.';
            } else {
                session_regenerate_id(true);
                $_SESSION['admin_id'] = (int)$admin['id'];
                $_SESSION['admin_name'] = $admin['name'];
                unset($_SESSION['csrf_token']);
                header('Location: ' . $adminUrl, true, 303);
                exit;
            }
        } catch (Throwable $e) {
            error_log('AraçBaşı admin login: '.$e->getMessage());
            $error = 'Giriş şu anda tamamlanamadı.';
        }
    }
}
?>
<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Yönetici Girişi — AraçBaşı</title><link rel="stylesheet" href="../assets/css/base.css?v=<?=rawurlencode(site_css_version())?>">
<link rel="stylesheet" href="../assets/css/auth.css?v=<?=rawurlencode(site_css_version())?>">
<link rel="stylesheet" href="../assets/css/navigation.css?v=<?=rawurlencode(site_css_version())?>"></head><body class="auth-page">
<header class="auth-header"><a class="brand" href="../"><span class="brand-mark">A</span><span>Araç<span class="brand-accent">Başı</span></span></a></header>
<main class="auth-main"><section class="auth-card"><span class="section-kicker">GÜVENLİ YÖNETİM</span><h1>Yönetici girişi</h1><p class="auth-intro">Bu alan yalnızca ayrı yönetici hesabı olan kişilere açıktır.</p>
<?php if(isset($_GET['created'])):?><div class="account-details">İlk yönetici oluşturuldu. Şimdi giriş yapabilirsin.</div><?php endif;?>
<?php if($error!==''):?><div class="auth-alert" role="alert"><?=htmlspecialchars($error,ENT_QUOTES,'UTF-8')?></div><?php endif;?>
<form method="post" class="auth-form"><input type="hidden" name="csrf_token" value="<?=htmlspecialchars(auth_csrf_token(),ENT_QUOTES,'UTF-8')?>"><label>E-posta<input type="email" name="email" autocomplete="username" required value="<?=htmlspecialchars($email,ENT_QUOTES,'UTF-8')?>"></label><label>Şifre<input type="password" name="password" autocomplete="current-password" required></label><button class="auth-submit" type="submit">Yönetim paneline gir</button></form>
<p class="auth-switch"><a href="../">← Siteye dön</a></p></section></main></body></html>
