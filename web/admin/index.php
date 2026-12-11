<?php
declare(strict_types=1);
require __DIR__ . '/guard.php';
$pdo = auth_db();
$adminBase = rtrim(dirname(dirname(str_replace('\\\\', '/', (string)($_SERVER['SCRIPT_NAME'] ?? '/aracbasi/admin/index.php')))), '/');
$adminUrl = rtrim($adminBase, '/') . '/admin';
$error = '';
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    if (!auth_verify_csrf()) {
        $error = 'Oturum doğrulaması başarısız.';
    } elseif (isset($_POST['refresh_site_css'])) {
        $pdo->exec("CREATE TABLE IF NOT EXISTS site_settings (
            setting_key VARCHAR(100) NOT NULL PRIMARY KEY,
            setting_value VARCHAR(255) NOT NULL,
            updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
        $version = bin2hex(random_bytes(12));
        $stmt = $pdo->prepare("INSERT INTO site_settings (setting_key, setting_value) VALUES ('css_version', :version) ON DUPLICATE KEY UPDATE setting_value=VALUES(setting_value)");
        $stmt->execute(['version' => $version]);
        header('Location: ' . $adminUrl . '?css_refreshed=1', true, 303);
        exit;
    } else {
        $id = filter_input(INPUT_POST, 'listing_id', FILTER_VALIDATE_INT);
        $action = (string)($_POST['action'] ?? '');
        $allowed = ['published','rejected','archived'];
        if (!$id || !in_array($action, $allowed, true)) {
            $error = 'Geçersiz işlem.';
        } else {
            $stmt = $pdo->prepare("UPDATE listings SET status=:status, published_at=CASE WHEN :published='published' THEN COALESCE(published_at,NOW()) ELSE published_at END WHERE id=:id");
            $stmt->execute(['status'=>$action,'published'=>$action,'id'=>$id]);
            header('Location: ' . $adminUrl . '?updated=1', true, 303); exit;
        }
    }
}
$stats = [
 'users'=>(int)$pdo->query('SELECT COUNT(*) FROM users')->fetchColumn(),
 'listings'=>(int)$pdo->query('SELECT COUNT(*) FROM listings')->fetchColumn(),
 'pending'=>(int)$pdo->query("SELECT COUNT(*) FROM listings WHERE status='pending'")->fetchColumn(),
 'published'=>(int)$pdo->query("SELECT COUNT(*) FROM listings WHERE status='published'")->fetchColumn(),
];
$listings = $pdo->query("SELECT l.id,l.title,l.city,l.price,l.status,l.created_at,u.name AS seller,c.name AS category FROM listings l JOIN users u ON u.id=l.user_id JOIN categories c ON c.id=l.category_id ORDER BY FIELD(l.status,'pending','published','rejected','sold','archived'),l.created_at DESC LIMIT 100")->fetchAll();
function h($v): string { return htmlspecialchars((string)$v,ENT_QUOTES,'UTF-8'); }
?>
<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>AraçBaşı Yönetim</title><link rel="stylesheet" href="../assets/css/base.css?v=<?=rawurlencode(site_css_version())?>">
<link rel="stylesheet" href="../assets/css/auth.css?v=<?=rawurlencode(site_css_version())?>">
<link rel="stylesheet" href="../assets/css/navigation.css?v=<?=rawurlencode(site_css_version())?>"><style>
.admin-wrap{width:min(1180px,calc(100% - 32px));margin:36px auto}.admin-top{display:flex;justify-content:space-between;align-items:center;gap:16px;margin-bottom:28px}.admin-top h1{margin:0;font:800 28px Manrope,sans-serif}.admin-stats{display:grid;grid-template-columns:repeat(4,1fr);gap:14px;margin-bottom:28px}.admin-stat,.admin-table-wrap{background:#fff;border:1px solid var(--line);border-radius:12px;padding:18px}.admin-stat span{display:block;color:var(--muted);font-size:12px}.admin-stat strong{display:block;margin-top:8px;font-size:25px}.admin-table-wrap{overflow:auto;padding:0}.admin-table{width:100%;border-collapse:collapse;min-width:760px;font-size:13px}.admin-table th,.admin-table td{padding:13px 14px;text-align:left;border-bottom:1px solid var(--line)}.admin-table th{background:#f7f9fc;color:#66738a}.admin-actions{display:flex;gap:7px}.admin-actions button{border:0;border-radius:6px;padding:7px 9px;cursor:pointer;font-weight:700}.approve{background:#e7f7ef;color:#147a50}.reject{background:#fff0f0;color:#a53d3d}.admin-muted{color:#8190a5}.admin-logout{color:var(--blue);font-weight:700;font-size:13px}.admin-tools{display:flex;align-items:center;gap:10px;flex-wrap:wrap}.admin-refresh{display:inline-flex;align-items:center;gap:7px;padding:9px 12px;border:1px solid #d8e2f4;border-radius:8px;background:#fff;color:var(--blue);font:700 12px "DM Sans",sans-serif;cursor:pointer}.admin-refresh:hover{background:#f0f5ff}.admin-refresh svg{width:16px;height:16px;fill:none;stroke:currentColor;stroke-width:2;stroke-linecap:round;stroke-linejoin:round}@media(max-width:700px){.admin-stats{grid-template-columns:repeat(2,1fr)}.admin-top h1{font-size:22px}}
</style></head><body class="auth-page"><main class="admin-wrap">
<div class="admin-top"><div><span class="section-kicker">ARAÇBAŞI YÖNETİM</span><h1>Merhaba, <?=h($_SESSION['admin_name']??'Yönetici')?></h1></div><div class="admin-tools"><form method="post" class="admin-refresh-form"><input type="hidden" name="csrf_token" value="<?=h(auth_csrf_token())?>"><button class="admin-refresh" name="refresh_site_css" value="1" type="submit" title="Sitenin tüm sayfalarındaki CSS önbellek sürümünü yenile">↻ Tüm site CSS'lerini yenile</button></form><form method="post" action="admin/logout"><input type="hidden" name="csrf_token" value="<?=h(auth_csrf_token())?>"><button class="admin-logout" style="border:0;background:none;cursor:pointer">Güvenli çıkış</button></form></div></div>
<?php if($error!==''):?><div class="auth-alert"><?=h($error)?></div><?php endif;?>
<?php if(isset($_GET['css_refreshed'])):?><div class="account-details" style="margin-bottom:16px">Tüm sitenin CSS önbellek sürümü yenilendi. Yeni ziyaretlerde ve sayfa yenilemelerinde güncel tasarım yüklenecek.</div><?php endif;?>
<?php if(isset($_GET['updated'])):?><div class="account-details" style="margin-bottom:16px">İlan durumu güncellendi.</div><?php endif;?>
<div class="admin-stats"><?php foreach(['Kullanıcı'=>$stats['users'],'Toplam ilan'=>$stats['listings'],'Onay bekleyen'=>$stats['pending'],'Yayındaki ilan'=>$stats['published']] as $label=>$value):?><div class="admin-stat"><span><?=h($label)?></span><strong><?=number_format($value,0,',','.')?></strong></div><?php endforeach;?></div>
<h2>İlan yönetimi</h2><p class="admin-muted">Son 100 ilan. Onay bekleyen ilanları yayınlayabilir veya reddedebilirsin.</p>
<div class="admin-table-wrap"><table class="admin-table"><thead><tr><th>İlan</th><th>Satıcı</th><th>Kategori</th><th>Konum</th><th>Durum</th><th>İşlem</th></tr></thead><tbody>
<?php foreach($listings as $item):?><tr><td><strong><?=h($item['title'])?></strong><br><small><?=h($item['price']??'Fiyat belirtilmedi')?></small></td><td><?=h($item['seller'])?></td><td><?=h($item['category'])?></td><td><?=h($item['city'])?></td><td><?=h($item['status'])?></td><td><form class="admin-actions" method="post"><input type="hidden" name="csrf_token" value="<?=h(auth_csrf_token())?>"><input type="hidden" name="listing_id" value="<?=(int)$item['id']?>"><button class="approve" name="action" value="published">Yayınla</button><button class="reject" name="action" value="rejected">Reddet</button></form></td></tr><?php endforeach;?>
<?php if(!$listings):?><tr><td colspan="6">Henüz ilan bulunmuyor.</td></tr><?php endif;?></tbody></table></div>
</main></body></html>