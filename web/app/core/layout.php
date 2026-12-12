<?php
declare(strict_types=1);
function admin_header(string $title): void {
 $a=$GLOBALS['current_admin']??[];$u=e((string)($a['username']??'Yönetici'));$t=e($title);$url=static fn(string $p):string=>e(app_url($p));
 $initial=e(mb_strtoupper(mb_substr((string)($a['username']??'A'),0,1)));
 echo '<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta name="robots" content="noindex,nofollow"><title>'.$t.' · Viondate</title><link rel="stylesheet" href="'.$url('/assets/admin.css').'"></head><body>
 <input class="nav-check" type="checkbox" id="nav-toggle"><label class="menu-toggle" for="nav-toggle" aria-label="Sol menüyü aç"><span></span><span></span><span></span></label><label class="nav-overlay left-overlay" for="nav-toggle" aria-label="Sol menüyü kapat"></label>
 <input class="account-check" type="checkbox" id="account-toggle"><label class="account-toggle" for="account-toggle" aria-label="Yönetici menüsünü aç">Yönetici ☰</label><label class="nav-overlay right-overlay" for="account-toggle" aria-label="Yönetici menüsünü kapat"></label>
 <div class="shell"><aside class="sidebar"><a class="brand" href="'.$url('/admin/').'">VIONDATE<span>ADMIN PANEL</span></a><div class="side-caption">ANA MENÜ</div><nav>
 <a href="'.$url('/admin/').'"><span>▦</span>Genel Bakış</a><a href="'.$url('/admin/users.php').'"><span>♙</span>Kullanıcılar</a><a href="'.$url('/admin/reports.php').'"><span>⚑</span>Şikâyetler</a><a href="'.$url('/admin/settings.php').'"><span>⚙</span>Uygulama Ayarları</a></nav>
 <div class="side-bottom"><small>OTURUM AÇAN</small><strong>'.$u.'</strong><span>Yönetici</span></div></aside>
 <main class="main"><header class="topbar"><div class="page-heading"><span class="eyebrow">VIONDATE / YÖNETİM</span><h1>'.$t.'</h1></div></header>';
}
function admin_footer():void {
 $a=$GLOBALS['current_admin']??[];$u=e((string)($a['username']??'Yönetici'));$url=static fn(string $p):string=>e(app_url($p));$initial=e(mb_strtoupper(mb_substr((string)($a['username']??'A'),0,1)));
 echo '</main><aside class="account-sidebar"><div class="account-heading"><span class="eyebrow">HESAP MERKEZİ</span><h2>Yönetici</h2></div><div class="account-profile"><span class="admin-avatar">'.$initial.'</span><strong>'.$u.'</strong><small>Yönetici hesabı</small></div><nav class="account-nav"><a href="'.$url('/admin/password.php').'"><span>♧</span>Şifre değiştir</a><button class="tool-css" type="button" id="css-refresh"><span>⟳</span>CSS yenile</button><a class="account-logout" href="'.$url('/admin/logout.php').'"><span>↪</span>Güvenli çıkış yap</a></nav><div class="account-note">Hesap ve oturum işlemleri</div></aside></div><script>
 (function(){
 const key="viondate_admin_css_version",links=Array.from(document.querySelectorAll("link[rel=stylesheet]"));
 function apply(v){links.forEach(function(link){const u=new URL(link.href,location.href);u.searchParams.set("v",v);link.href=u.toString();});}
 const saved=localStorage.getItem(key);if(saved)apply(saved);
 const button=document.getElementById("css-refresh");
 if(button)button.addEventListener("click",function(){const v=String(Date.now());localStorage.setItem(key,v);apply(v);button.innerHTML="<span>✓</span> CSS yenilendi";button.classList.add("is-refreshed");});
 })();
 </script></body></html>';
}
