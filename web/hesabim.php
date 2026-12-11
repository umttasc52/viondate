<?php
declare(strict_types=1);
require __DIR__ . '/includes/auth.php';
$user = auth_require_user();
?>
<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Hesabım — AracBasi</title><link rel="stylesheet" href="assets/css/site.css"></head>
<body class="auth-page"><header class="auth-header"><a class="brand" href="index.php"><span class="brand-mark">A</span><span>arac<span class="brand-accent">basi</span></span></a><a href="cikis-onay.php">Çıkış yap</a></header>
<main class="auth-main"><section class="auth-card"><span class="section-kicker">HESABIN</span><h1>Merhaba, <?= htmlspecialchars($user['name'], ENT_QUOTES, 'UTF-8') ?></h1><p class="auth-intro">AracBasi hesabına başarıyla giriş yaptın.</p><div class="account-details"><strong><?= htmlspecialchars($user['email'], ENT_QUOTES, 'UTF-8') ?></strong><span>Üyelik aktif</span></div><a class="auth-submit account-button" href="index.php">Ana sayfaya dön</a></section></main></body></html>
