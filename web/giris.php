<?php
declare(strict_types=1);
require __DIR__ . '/includes/auth.php';
auth_require_guest();

$error = '';
$email = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $email = mb_strtolower(trim((string)($_POST['email'] ?? '')), 'UTF-8');
    $password = (string)($_POST['password'] ?? '');

    if (!auth_verify_csrf()) {
        $error = 'Oturum doğrulaması başarısız. Sayfayı yenileyip tekrar deneyin.';
    } elseif (!filter_var($email, FILTER_VALIDATE_EMAIL) || $password === '') {
        $error = 'E-posta ve şifrenizi kontrol edin.';
    } else {
        try {
            $stmt = auth_db()->prepare('SELECT id, name, email, password_hash, status FROM users WHERE email = :email LIMIT 1');
            $stmt->execute(['email' => $email]);
            $user = $stmt->fetch();
            if (!$user || $user['status'] !== 'active' || !password_verify($password, $user['password_hash'])) {
                $error = 'E-posta veya şifre hatalı.';
            } else {
                if (password_needs_rehash($user['password_hash'], PASSWORD_DEFAULT)) {
                    $update = auth_db()->prepare('UPDATE users SET password_hash = :hash WHERE id = :id');
                    $update->execute(['hash' => password_hash($password, PASSWORD_DEFAULT), 'id' => $user['id']]);
                }
                session_regenerate_id(true);
                $_SESSION['user'] = [
                    'id' => (int)$user['id'],
                    'name' => $user['name'],
                    'email' => $user['email'],
                ];
                unset($_SESSION['csrf_token']);
                auth_redirect('hesabim');
            }
        } catch (Throwable $e) {
            error_log('AraçBaşı login error: ' . $e->getMessage());
            $error = 'Giriş şu anda tamamlanamadı. Lütfen daha sonra tekrar deneyin.';
        }
    }
}
?>
<!doctype html>
<html lang="tr"><head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="description" content="AraçBaşı hesabına giriş yap."><title>Giriş Yap — AraçBaşı</title>
<link rel="stylesheet" href="assets/css/base.css?v=<?=rawurlencode(site_css_version())?>">
<link rel="stylesheet" href="assets/css/auth.css?v=<?=rawurlencode(site_css_version())?>">
<link rel="stylesheet" href="assets/css/navigation.css?v=<?=rawurlencode(site_css_version())?>">
</head><body class="auth-page">
<header class="auth-header"><a class="brand" href="./"><span class="brand-mark">A</span><span>Araç<span class="brand-accent">Başı</span></span></a><a href="kayit">Aramıza yeni mi katılıyorsun? <strong>Kayıt ol</strong></a></header>
<main class="auth-main"><section class="auth-card">
<a class="auth-back" href="./">← Ana sayfaya dön</a>
<span class="section-kicker">TEKRAR HOŞ GELDİN</span><h1>Hesabına giriş yap</h1><p class="auth-intro">İlanlarını ve hesap bilgilerini yönetmek için giriş yap.</p>
<?php if ($error !== ''): ?><div class="auth-alert" role="alert"><?= htmlspecialchars($error, ENT_QUOTES, 'UTF-8') ?></div><?php endif; ?>
<form method="post" action="giris" class="auth-form">
<input type="hidden" name="csrf_token" value="<?= htmlspecialchars(auth_csrf_token(), ENT_QUOTES, 'UTF-8') ?>">
<label>E-posta adresi<input name="email" type="email" autocomplete="email" maxlength="190" required value="<?= htmlspecialchars($email, ENT_QUOTES, 'UTF-8') ?>" placeholder="ornek@mail.com"></label>
<label>Şifre<input name="password" type="password" autocomplete="current-password" required placeholder="Şifreniz"></label>
<button class="auth-submit" type="submit">Giriş yap <span>→</span></button>
</form>
<p class="auth-switch">Henüz hesabın yok mu? <a href="kayit">Ücretsiz kayıt ol</a></p>
</section></main>
<footer class="auth-footer">© <?= date('Y') ?> AraçBaşı · Ücretsiz ilan platformu</footer>
<?php require __DIR__ . '/includes/bottom-nav.php'; ?>
</body></html>
