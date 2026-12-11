<?php
declare(strict_types=1);
?><!doctype html>
<html lang="tr">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="description" content="AracBasi - Ücretsiz ilan platformu.">
  <title>AracBasi — Ücretsiz İlan Platformu</title>
  <link rel="stylesheet" href="/assets/css/site.css">
</head>
<body>
  <header class="site-header">
    <a class="brand" href="/">AracBasi</a>
    <nav><a href="#kategoriler">Kategoriler</a><a href="/admin/">Yönetim</a></nav>
  </header>
  <main class="hero">
    <p class="eyebrow">ÜCRETSİZ İLAN PLATFORMU</p>
    <h1>Aradığını bul.<br><span>İlanını ücretsiz yayınla.</span></h1>
    <p>Vasıta, emlak ve ikinci el ilanları tek yerde. AracBasi yakında hizmetinizde.</p>
    <a class="button" href="#kategoriler">Kategorileri keşfet</a>
  </main>
  <section id="kategoriler" class="categories">
    <h2>Kategoriler</h2>
    <div class="category-grid">
      <article>🚗 <strong>Vasıta</strong></article>
      <article>🏠 <strong>Emlak</strong></article>
      <article>📱 <strong>Elektronik</strong></article>
      <article>🛋️ <strong>İkinci El</strong></article>
      <article>🧰 <strong>İş ve Hizmet</strong></article>
    </div>
  </section>
  <footer>© <?= date('Y') ?> AracBasi. Tüm hakları saklıdır.</footer>
</body>
</html>
