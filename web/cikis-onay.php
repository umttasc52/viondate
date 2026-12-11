<?php
declare(strict_types=1);
require __DIR__ . '/includes/auth.php';
auth_require_user();
?>
<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Çıkış — AraçBaşı</title><link rel="stylesheet" href="assets/css/base.css?v=<?=rawurlencode(site_css_version())?>">
<link rel="stylesheet" href="assets/css/auth.css?v=<?=rawurlencode(site_css_version())?>">
<link rel="stylesheet" href="assets/css/navigation.css?v=<?=rawurlencode(site_css_version())?>"></head><body class="auth-page"><main class="auth-main"><section class="auth-card"><h1>Çıkış yapmak istiyor musun?</h1><form method="post" action="cikis"><input type="hidden" name="csrf_token" value="<?= htmlspecialchars(auth_csrf_token(), ENT_QUOTES, 'UTF-8') ?>"><button class="auth-submit" type="submit">Evet, çıkış yap</button></form><p class="auth-switch"><a href="hesabim">Vazgeç</a></p></section></main><?php require __DIR__ . '/includes/bottom-nav.php'; ?>
</body></html>
