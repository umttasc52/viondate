<?php
// AracBasi deployment test page.
header('Content-Type: text/html; charset=utf-8');
?>
<!doctype html>
<html lang="tr">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>AracBasi PHP Test</title>
  <style>
    body{font-family:system-ui,sans-serif;max-width:640px;margin:12vh auto;padding:24px;color:#172033;background:#f4f6fb}
    main{background:#fff;border-radius:16px;padding:28px;box-shadow:0 8px 30px #17203312}
    .ok{color:#16834a;font-weight:700}
  </style>
</head>
<body>
  <main>
    <h1>AracBasi PHP Test</h1>
    <p class="ok">PHP dosyası başarıyla çalışıyor.</p>
    <p>Sunucu zamanı: <?= htmlspecialchars(date('d.m.Y H:i:s'), ENT_QUOTES, 'UTF-8') ?></p>
  </main>
</body>
</html>
