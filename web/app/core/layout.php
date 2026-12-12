<?php
declare(strict_types=1);

function admin_header(string $title): void {
    $admin = $GLOBALS['current_admin'] ?? [];
    $username = e((string)($admin['username'] ?? 'Yönetici'));
    $safeTitle = e($title);
    $url = static fn(string $path): string => e(app_url($path));
    $initial = e(mb_strtoupper(mb_substr((string)($admin['username'] ?? 'A'), 0, 1)));
    $settingsLink = (($_SESSION['admin_role'] ?? '') === 'superadmin')
        ? '<a class="nav-link" href="' . $url('/admin/settings.php') . '"><span class="nav-icon">⚙</span><span>Uygulama ayarları</span></a>'
        : '';

    echo '<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta name="robots" content="noindex,nofollow"><title>' . $safeTitle . ' · Viondate</title><link rel="stylesheet" href="' . $url('/assets/admin.css?v=admin-20261212-3') . '"></head><body>
    <input class="nav-check" type="checkbox" id="nav-toggle">
    <label class="menu-toggle" for="nav-toggle" aria-label="Sol menüyü aç"><span></span><span></span><span></span></label>
    <label class="nav-overlay left-overlay" for="nav-toggle" aria-label="Sol menüyü kapat"></label>
    <input class="account-check" type="checkbox" id="account-toggle">
    <label class="account-toggle" for="account-toggle" aria-label="Hesap menüsünü aç">⋮</label>
    <label class="nav-overlay right-overlay" for="account-toggle" aria-label="Yönetici menüsünü kapat"></label>
    <div class="shell">
        <aside class="sidebar">
            <a class="brand" href="' . $url('/admin/') . '">VIONDATE<span>ADMIN PANEL</span></a>
            <nav class="admin-nav">
                <div class="nav-group"><div class="side-caption">GENEL</div>
                    <a class="nav-link" href="' . $url('/admin/') . '"><span class="nav-icon">▦</span><span>Genel Bakış</span></a>
                </div>
                <div class="nav-group"><div class="side-caption">KULLANICI YÖNETİMİ</div>
                    <a class="nav-link" href="' . $url('/admin/users.php') . '"><span class="nav-icon">♙</span><span>Kullanıcılar</span></a>
                    <span class="nav-link is-disabled"><span class="nav-icon">◎</span><span>Profil yönetimi</span><small>Yakında</small></span>
                    <span class="nav-link is-disabled"><span class="nav-icon">▧</span><span>Fotoğraf inceleme</span><small>Yakında</small></span>
                </div>
                <div class="nav-group"><div class="side-caption">ETKİLEŞİM</div>
                    <span class="nav-link is-disabled"><span class="nav-icon">♡</span><span>Beğeniler ve eşleşmeler</span><small>Yakında</small></span>
                    <span class="nav-link is-disabled"><span class="nav-icon">▤</span><span>Mesajlar</span><small>Yakında</small></span>
                    <span class="nav-link is-disabled"><span class="nav-icon">♧</span><span>Bildirimler</span><small>Yakında</small></span>
                </div>
                <div class="nav-group"><div class="side-caption">GÜVENLİK</div>
                    <a class="nav-link" href="' . $url('/admin/reports.php') . '"><span class="nav-icon">⚑</span><span>Şikâyetler</span></a>
                    <span class="nav-link is-disabled"><span class="nav-icon">⊘</span><span>Engellemeler</span><small>Yakında</small></span>
                    <span class="nav-link is-disabled"><span class="nav-icon">◷</span><span>Moderasyon geçmişi</span><small>Yakında</small></span>
                </div>
                <div class="nav-group"><div class="side-caption">SİSTEM</div>
                    ' . $settingsLink . '
                    <span class="nav-link is-disabled"><span class="nav-icon">♙</span><span>Yönetici hesapları</span><small>Yakında</small></span>
                    <span class="nav-link is-disabled"><span class="nav-icon">≡</span><span>İşlem kayıtları</span><small>Yakında</small></span>
                </div>
            </nav>
        </aside>
        <main class="main">
            <header class="topbar"><div class="page-heading"><span class="eyebrow">VIONDATE / YÖNETİM</span><h1>' . $safeTitle . '</h1></div></header>';
}

function admin_footer(): void {
    $admin = $GLOBALS['current_admin'] ?? [];
    $username = e((string)($admin['username'] ?? 'Yönetici'));
    $url = static fn(string $path): string => e(app_url($path));
    $initial = e(mb_strtoupper(mb_substr((string)($admin['username'] ?? 'A'), 0, 1)));
    $csrf = e(csrf_token());

    echo '</main>
        <div class="account-dropdown">
            <div class="account-dropdown-user"><span class="admin-avatar">' . $initial . '</span><span><strong>' . $username . '</strong><small>Hesap</small></span></div>
            <nav class="account-nav">
                <a href="' . $url('/admin/password.php') . '"><span>♧</span>Şifre değiştir</a>
                <button class="tool-css" type="button" id="css-refresh"><span>⟳</span>CSS yenile</button>
                <form method="post" action="' . $url('/admin/logout.php') . '">
                    <input type="hidden" name="_csrf" value="' . $csrf . '">
                    <button class="account-logout" type="submit"><span>↪</span>Çıkış yap</button>
                </form>
            </nav>
        </div>
    </div>
    <script>
    (function () {
        const nav = document.getElementById("nav-toggle");
        const account = document.getElementById("account-toggle");
        if (nav && account) {
            nav.addEventListener("change", function () { if (nav.checked) account.checked = false; });
            account.addEventListener("change", function () { if (account.checked) nav.checked = false; });
        }
        document.addEventListener("keydown", function (event) {
            if (event.key === "Escape") {
                if (nav) nav.checked = false;
                if (account) account.checked = false;
            }
        });
        const refreshButton = document.getElementById("css-refresh");
        if (refreshButton) {
            refreshButton.addEventListener("click", function () {
                document.querySelectorAll('link[rel="stylesheet"]').forEach(function (link) {
                    const freshUrl = new URL(link.href, window.location.href);
                    freshUrl.searchParams.set("v", String(Date.now()));
                    link.href = freshUrl.toString();
                });
                refreshButton.innerHTML = "<span>✓</span> CSS yenilendi";
                refreshButton.classList.add("is-refreshed");
            });
        }
    })();
    </script>
    </body></html>';
}
