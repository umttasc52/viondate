<?php
declare(strict_types=1);
require_once __DIR__.'/../app/core/auth.php';

$error = '';
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    csrf_validate();
    $identity = trim((string)($_POST['identity'] ?? ''));
    $password = (string)($_POST['password'] ?? '');

    if ($identity === '' || strlen($identity) > 190 || strlen($password) > 4096) {
        $error = 'Giriş bilgileri hatalı veya hesap devre dışı.';
    } elseif (login_throttled($identity)) {
        $error = 'Çok fazla başarısız deneme. 15 dakika sonra tekrar deneyin.';
    } else {
        $q = $pdo->prepare('SELECT id, username, password_hash, role, is_active FROM admin_users WHERE username = ? OR email = ? LIMIT 1');
        $q->execute([$identity, $identity]);
        $admin = $q->fetch();

        if ($admin && (int)$admin['is_active'] === 1 && password_verify($password, $admin['password_hash'])) {
            record_attempt(true, $identity);
            session_regenerate_id(true);
            $_SESSION['admin_id'] = (int)$admin['id'];
            $_SESSION['admin_role'] = $admin['role'];

            $update = $pdo->prepare('UPDATE admin_users SET last_login_at = NOW() WHERE id = ?');
            $update->execute([(int)$admin['id']]);
            audit_log('admin.login');
            header('Location: ' . app_url('/admin/dashboard.php'));
            exit;
        }

        record_attempt(false, $identity);
        usleep(random_int(150000, 350000));
        $error = 'Giriş bilgileri hatalı veya hesap devre dışı.';
    }
}
?>
<!doctype html>
<html lang="tr">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="robots" content="noindex,nofollow">
<title>Yönetici Girişi · Viondate</title>
<link rel="stylesheet" href="../assets/admin.css">
</head>
<body class="auth-page">
<form class="auth-card" method="post">
    <div class="brand">VIONDATE<span>ADMIN</span></div>
    <p class="eyebrow">YÖNETİM MERKEZİ</p>
    <h1>Yönetici girişi</h1>
    <p class="muted">Yönetim paneline devam edin.</p>
    <?php if ($error !== ''): ?><div class="alert"><?= e($error) ?></div><?php endif; ?>
    <input type="hidden" name="_csrf" value="<?= e(csrf_token()) ?>">
    <label>Kullanıcı adı veya e-posta
        <input name="identity" required maxlength="190" autocomplete="username">
    </label>
    <label>Parola
        <input type="password" name="password" required maxlength="4096" autocomplete="current-password">
    </label>
    <button class="button" type="submit">Giriş yap</button>
    <div class="auth-foot">Viondate · Güvenli yönetim paneli</div>
</form>
</body>
</html>
