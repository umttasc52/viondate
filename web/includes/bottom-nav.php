<?php
declare(strict_types=1);
require_once __DIR__ . '/auth.php';

$navDir = str_replace('\\\\', '/', dirname((string)($_SERVER['SCRIPT_NAME'] ?? '/')));
$navBase = ($navDir === '/' || $navDir === '.') ? '' : rtrim($navDir, '/');
$navUser = auth_current_user();
$navPage = basename((string)($_SERVER['SCRIPT_NAME'] ?? 'index.php'), '.php');
$navHome = $navBase . '/';
$navProfile = $navUser ? $navBase . '/hesabim' : $navBase . '/giris';
$navPost = $navBase . '/#ilan-ver';
?>
<nav class="bottom-nav" aria-label="Alt menü">
  <a class="bottom-nav-item <?= $navPage === 'index' ? 'is-active' : '' ?>" href="<?= htmlspecialchars($navHome, ENT_QUOTES, 'UTF-8') ?>" aria-label="Ana sayfa">
    <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m3 10 9-7 9 7v10a1 1 0 0 1-1 1h-5v-7H9v7H4a1 1 0 0 1-1-1z"/></svg><span>Ana Sayfa</span>
  </a>
  <a class="bottom-nav-item" href="<?= htmlspecialchars($navHome . '#kategoriler', ENT_QUOTES, 'UTF-8') ?>" aria-label="Kategoriler">
    <svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/></svg><span>Kategoriler</span>
  </a>
  <a class="bottom-nav-item bottom-nav-post" href="<?= htmlspecialchars($navPost, ENT_QUOTES, 'UTF-8') ?>" aria-label="İlan ver">
    <span class="bottom-nav-post-icon"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 5v14M5 12h14"/></svg></span><span>İlan Ver</span>
  </a>
  <a class="bottom-nav-item <?= $navPage === 'hesabim' ? 'is-active' : '' ?>" href="<?= htmlspecialchars($navProfile, ENT_QUOTES, 'UTF-8') ?>" aria-label="Profil">
    <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/></svg><span>Profil</span>
  </a>
</nav>
