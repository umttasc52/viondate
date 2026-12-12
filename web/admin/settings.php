<?php
declare(strict_types=1);
require_once __DIR__.'/../app/core/bootstrap.php';
require_role(['superadmin']);
require_once __DIR__.'/../app/core/layout.php';

// Yalnızca panelde gösterilmesi güvenli, bilinen ayarları listele.
$visibleSettings = ['app_name' => 'Uygulama adı', 'app_timezone' => 'Saat dilimi'];
$placeholders = implode(',', array_fill(0, count($visibleSettings), '?'));
$q = $pdo->prepare("SELECT setting_key, setting_value FROM app_settings WHERE setting_key IN ($placeholders) ORDER BY setting_key");
$q->execute(array_keys($visibleSettings));
$rows = $q->fetchAll();

admin_header('Ayarlar');
?>
<section class="panel">
    <h2>Uygulama ayarları</h2>
    <p>Yalnızca herkese açık uygulama ayarları gösterilir. Gizli yapılandırmalar bu ekrana alınmaz.</p>
    <div class="table-wrap">
        <table>
            <thead><tr><th>Ayar</th><th>Değer</th></tr></thead>
            <tbody>
            <?php foreach ($rows as $row): ?>
                <tr>
                    <td><?= e($visibleSettings[$row['setting_key']] ?? $row['setting_key']) ?></td>
                    <td><?= e($row['setting_value']) ?></td>
                </tr>
            <?php endforeach; ?>
            <?php if (!$rows): ?><tr><td colspan="2" class="empty">Henüz görüntülenecek ayar yok.</td></tr><?php endif; ?>
            </tbody>
        </table>
    </div>
</section>
<?php admin_footer(); ?>
