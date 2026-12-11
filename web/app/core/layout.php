<?php
declare(strict_types=1);

function admin_header(string $title): void
{
    $a = $GLOBALS['current_admin'] ?? [];
    $username = e((string)($a['username'] ?? 'Yönetici'));
    $safeTitle = e($title);
    $base = static fn(string $path): string => e(app_url($path));

    echo '<!doctype html>
<html lang="tr">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="robots" content="noindex,nofollow">
<title>' . $safeTitle . ' · Viondate</title>
<link rel="stylesheet" href="' . $base('/assets/admin.css') . '">
</head>
<body>
<div class="shell">
<aside class="sidebar">
<a class="brand" href="' . $base('/admin/') . '">VIONDATE<span>ADMIN</span></a>
<nav>
<a href="' . $base('/admin/') . '">Genel Bakış</a>
<a href="' . $base('/admin/users.php') . '">Kullanıcılar</a>
<a href="' . $base('/admin/reports.php') . '">Şikâyetler</a>
<a href="' . $base('/admin/settings.php') . '">Ayarlar</a>
</nav>
<div class="side-bottom">' . $username . '<a href="' . $base('/admin/logout.php') . '">Güvenli çıkış</a></div>
</aside>
<main class="main">
<header class="topbar">
<div><span class="eyebrow">YÖNETİM MERKEZİ</span><h1>' . $safeTitle . '</h1></div>
<span class="secure">● Güvenli oturum</span>
</header>';
}

function admin_footer(): void
{
    echo '</main></div></body></html>';
}
