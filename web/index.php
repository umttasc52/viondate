<?php
declare(strict_types=1);
require_once __DIR__ . '/includes/auth.php';

$listings = [
    ['category' => 'Vasıta', 'title' => '2021 Model Temiz Aile Aracı', 'location' => 'Samsun / Atakum', 'price' => '845.000 TL', 'tag' => 'Vasıta', 'tone' => 'car'],
    ['category' => 'Emlak', 'title' => 'Denize Yakın 3+1 Daire', 'location' => 'Samsun / İlkadım', 'price' => '3.250.000 TL', 'tag' => 'Emlak', 'tone' => 'home'],
    ['category' => 'Elektronik', 'title' => 'Az Kullanılmış Dizüstü Bilgisayar', 'location' => 'İstanbul / Kadıköy', 'price' => '24.500 TL', 'tag' => 'Elektronik', 'tone' => 'tech'],
    ['category' => 'İkinci El', 'title' => 'Modern Köşe Koltuk Takımı', 'location' => 'Ankara / Çankaya', 'price' => '18.000 TL', 'tag' => 'İkinci El', 'tone' => 'home'],
    ['category' => 'Vasıta', 'title' => 'Bakımlı Şehir İçi Motosiklet', 'location' => 'İzmir / Bornova', 'price' => '112.000 TL', 'tag' => 'Vasıta', 'tone' => 'bike'],
    ['category' => 'İş ve Hizmet', 'title' => 'Elektrik Tesisatı Ustası', 'location' => 'Samsun / Canik', 'price' => 'Fiyat için arayın', 'tag' => 'Hizmet', 'tone' => 'tools'],
];

$categories = [
    ['icon' => '🚗', 'name' => 'Vasıta', 'count' => 'Araç ve motosiklet'],
    ['icon' => '🏠', 'name' => 'Emlak', 'count' => 'Konut, arsa, iş yeri'],
    ['icon' => '📱', 'name' => 'Elektronik', 'count' => 'Telefon, bilgisayar'],
    ['icon' => '🛋️', 'name' => 'İkinci El', 'count' => 'Ev ve yaşam'],
    ['icon' => '🧰', 'name' => 'İş ve Hizmet', 'count' => 'Usta ve hizmetler'],
];
?>
<!doctype html>
<html lang="tr">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="description" content="AraçBaşı'nda vasıta, emlak, elektronik ve ikinci el ilanlarını keşfet. İlan vermek ücretsiz.">
  <title>AraçBaşı — Ücretsiz İlan Platformu</title>
  <link rel="stylesheet" href="assets/css/base.css?v=<?=rawurlencode(site_css_version())?>">
  <link rel="stylesheet" href="assets/css/auth.css?v=<?=rawurlencode(site_css_version())?>">
  <link rel="stylesheet" href="assets/css/navigation.css?v=<?=rawurlencode(site_css_version())?>">
  <script type="module" src="assets/js/site.js"></script>
</head>
<body>
  <div class="topline"><div class="container topline-inner"><span>AraçBaşı'nda ilan vermek ücretsiz.</span><div><a href="#nasil-calisir">Nasıl çalışır?</a><a href="admin">Yönetim</a></div></div></div>
  <header class="header">
    <div class="container header-inner">
      <a class="brand" href="./" aria-label="AraçBaşı ana sayfa"><span class="brand-mark">A</span><span>Araç<span class="brand-accent">Başı</span></span></a>
      <nav class="main-nav" aria-label="Ana menü">
        <a href="#kategoriler">Kategoriler</a>
        <a href="#ilanlar">Son İlanlar</a>
        <a href="#nasil-calisir">Hakkımızda</a>
      </nav>
      <div class="header-actions">
        <a class="login-link" href="giris">Giriş Yap</a>
        <a class="post-button" href="kayit"><span>＋</span> Ücretsiz İlan Ver</a>
      </div>
    </div>
  </header>

  <main>
    <section class="hero">
      <div class="container hero-inner">
        <div class="hero-copy">
          <span class="eyebrow"><span class="eyebrow-dot"></span> YENİ NESİL ÜCRETSİZ İLAN PLATFORMU</span>
          <h1>Aradığın burada,<br><span>aradığın kadar kolay.</span></h1>
          <p>İhtiyacını bul, kullanmadığını değerlendir. AraçBaşı'nda ilan vermek de aramak da ücretsiz.</p>
        </div>
        <div class="search-panel" role="search">
          <div class="search-tabs"><span class="active">Tüm İlanlar</span><span>Satılık</span><span>Kiralık</span></div>
          <form id="search-form" class="search-form">
            <label class="search-field"><span>Ne arıyorsun?</span><input id="search-query" type="search" placeholder="Örn. satılık araba, daire, telefon..."></label>
            <label class="search-field category-field"><span>Kategori</span><select id="search-category"><option value="">Tüm kategoriler</option><?php foreach ($categories as $category): ?><option><?= htmlspecialchars($category['name'], ENT_QUOTES, 'UTF-8') ?></option><?php endforeach; ?></select></label>
            <label class="search-field location-field"><span>Konum</span><input id="search-location" type="text" placeholder="Şehir veya ilçe"></label>
            <button class="search-button" type="submit"><span>⌕</span> İlan Ara</button>
          </form>
          <div class="popular-searches"><span>Popüler:</span><a href="#ilanlar" data-search="otomobil">Otomobil</a><a href="#ilanlar" data-search="daire">Daire</a><a href="#ilanlar" data-search="telefon">Telefon</a></div>
        </div>
        <div class="hero-note"><span>✓</span> Ücretsiz ilan <span>✓</span> Kolay kullanım <span>✓</span> Herkes için açık</div>
      </div>
    </section>

    <section class="section categories-section" id="kategoriler">
      <div class="container">
        <div class="section-heading"><div><span class="section-kicker">KEŞFET</span><h2>İhtiyacına uygun kategoriyi seç</h2></div><a class="all-link" href="#ilanlar">Tüm ilanları gör <span>→</span></a></div>
        <div class="category-grid">
          <?php foreach ($categories as $category): ?>
            <button class="category-card" type="button" data-category="<?= htmlspecialchars($category['name'], ENT_QUOTES, 'UTF-8') ?>">
              <span class="category-icon"><?= $category['icon'] ?></span>
              <span class="category-name"><?= htmlspecialchars($category['name'], ENT_QUOTES, 'UTF-8') ?></span>
              <span class="category-count"><?= htmlspecialchars($category['count'], ENT_QUOTES, 'UTF-8') ?></span>
              <span class="category-arrow">↗</span>
            </button>
          <?php endforeach; ?>
        </div>
      </div>
    </section>

    <section class="section listings-section" id="ilanlar">
      <div class="container">
        <div class="section-heading"><div><span class="section-kicker">VİTRİN</span><h2>Öne çıkan ilanlar</h2><p class="section-subtitle">İlginizi çekebilecek güncel ilanlara göz atın.</p></div><span class="demo-label">ÖRNEK İLANLAR</span></div>
        <div class="listing-grid" id="listing-grid">
          <?php foreach ($listings as $i => $listing): ?>
            <article class="listing-card" data-category="<?= htmlspecialchars($listing['category'], ENT_QUOTES, 'UTF-8') ?>" data-search="<?= htmlspecialchars(mb_strtolower($listing['title'] . ' ' . $listing['location'] . ' ' . $listing['category'], 'UTF-8'), ENT_QUOTES, 'UTF-8') ?>">
              <div class="listing-image image-<?= htmlspecialchars($listing['tone'], ENT_QUOTES, 'UTF-8') ?>">
                <span class="listing-category"><?= htmlspecialchars($listing['tag'], ENT_QUOTES, 'UTF-8') ?></span>
                <span class="image-symbol"><?= ['car'=>'🚘','home'=>'🏡','tech'=>'💻','bike'=>'🏍️','tools'=>'🛠️'][$listing['tone']] ?></span>
                <button class="favorite-button" type="button" aria-label="Favorilere ekle" aria-pressed="false">♡</button>
              </div>
              <div class="listing-info">
                <h3><?= htmlspecialchars($listing['title'], ENT_QUOTES, 'UTF-8') ?></h3>
                <p class="listing-location"><span>⌖</span> <?= htmlspecialchars($listing['location'], ENT_QUOTES, 'UTF-8') ?></p>
                <div class="listing-bottom"><strong><?= htmlspecialchars($listing['price'], ENT_QUOTES, 'UTF-8') ?></strong><span><?= $i + 1 ?> gün önce</span></div>
              </div>
            </article>
          <?php endforeach; ?>
        </div>
        <p class="empty-state" id="empty-state" hidden>Aramana uygun ilan bulunamadı. Farklı bir kelime deneyebilirsin.</p>
        <div class="center-action"><a class="outline-button" href="#ilanlar">Daha fazla ilan keşfet <span>→</span></a></div>
      </div>
    </section>

    <section class="free-banner" id="ilan-ver">
      <div class="container free-banner-inner"><div><span class="section-kicker">ÜCRETSİZ VE KOLAY</span><h2>Sen de ilanını paylaş.</h2><p>AraçBaşı'nda ilan vermek için ücretli paket veya zorunlu üyelik yok.</p></div><a href="kayit" class="banner-button">Ücretsiz İlan Ver <span>→</span></a></div>
    </section>

    <section class="section how-section" id="nasil-calisir">
      <div class="container how-inner"><div><span class="section-kicker">ARACBASI NASIL ÇALIŞIR?</span><h2>Almak da satmak da<br>artık daha kolay.</h2></div><div class="how-steps"><article><span>01</span><h3>İlanını oluştur</h3><p>Ürününü veya hizmetini birkaç adımda tanıt.</p></article><article><span>02</span><h3>İlgilenenlere ulaş</h3><p>İlanını arayan kişiler kolayca keşfetsin.</p></article><article><span>03</span><h3>Güvenle iletişim kur</h3><p>Detayları konuş, alışverişini planla.</p></article></div></div>
    </section>
  </main>

  <footer class="footer">
    <div class="container footer-inner"><a class="brand footer-brand" href="./"><span class="brand-mark">A</span><span>Araç<span class="brand-accent">Başı</span></span></a><p>Herkes için ücretsiz ilan platformu.</p><span>© <?= date('Y') ?> AraçBaşı</span></div>
  </footer>
  <div class="toast" id="toast" role="status" aria-live="polite"></div>
  <?php require __DIR__ . '/includes/bottom-nav.php'; ?>

</body>
</html>
