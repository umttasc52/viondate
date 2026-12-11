<?php
declare(strict_types=1);
require __DIR__ . '/includes/auth.php';
auth_require_guest();

$error = '';
$name = '';
$email = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $name = trim((string)($_POST['name'] ?? ''));
    $email = mb_strtolower(trim((string)($_POST['email'] ?? '')), 'UTF-8');
    $password = (string)($_POST['password'] ?? '');
    $passwordConfirm = (string)($_POST['password_confirm'] ?? '');

    if (!auth_verify_csrf()) {
        $error = 'Oturum doğrulaması başarısız. Sayfayı yenileyip tekrar deneyin.';
    } elseif (mb_strlen($name, 'UTF-8') < 2 || mb_strlen($name, 'UTF-8') > 100) {
        $error = 'Ad soyad 2 ile 100 karakter arasında olmalı.';
    } elseif (!filter_var($email, FILTER_VALIDATE_EMAIL) || strlen($email) > 190) {
        $error = 'Geçerli bir e-posta adresi girin.';
    } elseif (strlen($password) < 8 || strlen($password) > 200) {
        $error = 'Şifreniz en az 8 karakter olmalı.';
    } elseif ($password !== $passwordConfirm) {
        $error = 'Şifreler eşleşmiyor.';
    } else {
        try {
            $pdo = auth_db();
            $check = $pdo->prepare('SELECT id FROM users WHERE email = :email LIMIT 1');
            $check->execute(['email' => $email]);
            if ($check->fetch()) {
                $error = 'Bu e-posta adresiyle zaten bir hesap var. Giriş yapabilirsiniz.';
            } else {
                $insert = $pdo->prepare(
                    "INSERT INTO users (name, email, password_hash, status) VALUES (:name, :email, :hash, 'active')"
                );
                $insert->execute([
                    'name' => $name,
                    'email' => $email,
                    'hash' => password_hash($password, PASSWORD_DEFAULT),
                ]);
                session_regenerate_id(true);
                $_SESSION['user'] = [
                    'id' => (int)$pdo->lastInsertId(),
                    'name' => $name,
                    'email' => $email,
                ];
                unset($_SESSION['csrf_token']);
                auth_redirect('hesabim');
            }
        } catch (Throwable $e) {
            error_log('AraçBaşı registration error: ' . $e->getMessage());
            $error = 'Kayıt şu anda tamamlanamadı. Lütfen daha sonra tekrar deneyin.';
        }
    }
}
?>
<!doctype html>
<html lang="tr"><head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="description" content="AraçBaşı'na ücretsiz üye ol."><title>Ücretsiz Kayıt Ol — AraçBaşı</title>
<link rel="stylesheet" href="assets/css/base.css?v=<?=rawurlencode(site_css_version())?>">
<link rel="stylesheet" href="assets/css/auth.css?v=<?=rawurlencode(site_css_version())?>">
<link rel="stylesheet" href="assets/css/navigation.css?v=<?=rawurlencode(site_css_version())?>">
</head><body class="auth-page">
<header class="auth-header"><a class="brand" href="./"><span class="brand-mark">A</span><span>Araç<span class="brand-accent">Başı</span></span></a><a href="giris">Zaten hesabın var mı? <strong>Giriş yap</strong></a></header>
<main class="auth-main"><section class="auth-card">
<a class="auth-back" href="./">← Ana sayfaya dön</a>
<span class="section-kicker">ARACBASI'NA KATIL</span><h1>Hesabını oluştur</h1><p class="auth-intro">Ücretsiz üyelikle ilanlarını ve hesabını tek yerden yönet.</p>
<?php if ($error !== ''): ?><div class="auth-alert" role="alert"><?= htmlspecialchars($error, ENT_QUOTES, 'UTF-8') ?></div><?php endif; ?>
<form method="post" action="kayit" class="auth-form" novalidate>
<input type="hidden" name="csrf_token" value="<?= htmlspecialchars(auth_csrf_token(), ENT_QUOTES, 'UTF-8') ?>">
<label>Ad soyad<input name="name" type="text" autocomplete="name" maxlength="100" required value="<?= htmlspecialchars($name, ENT_QUOTES, 'UTF-8') ?>" placeholder="Adınız ve soyadınız"></label>
<label>E-posta adresi<input name="email" type="email" autocomplete="email" maxlength="190" required value="<?= htmlspecialchars($email, ENT_QUOTES, 'UTF-8') ?>" placeholder="ornek@mail.com"></label>
<label>Şifre<input name="password" type="password" autocomplete="new-password" minlength="8" maxlength="200" required placeholder="En az 8 karakter"></label>
<label>Şifre tekrar<input name="password_confirm" type="password" autocomplete="new-password" minlength="8" maxlength="200" required placeholder="Şifrenizi tekrar girin"></label>
<button class="auth-submit" type="submit">Ücretsiz hesap oluştur <span>→</span></button>
</form>
<p class="auth-legal">Kayıt olarak hesap bilgilerinizin AraçBaşı hesabınızı oluşturmak ve yönetmek için işlenmesini kabul edersiniz. Kullanım ve gizlilik koşulları yayına alınmadan önce ayrıca eklenecektir.</p>
<p class="auth-switch">Zaten üye misin? <a href="giris">Giriş yap</a></p>
</section></main>
<footer class="auth-footer">© <?= date('Y') ?> AraçBaşı · Ücretsiz ilan platformu</footer>
<?php require __DIR__ . '/includes/bottom-nav.php'; ?>
</body></html>
