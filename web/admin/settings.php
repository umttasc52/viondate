<?php
declare(strict_types=1);
require_once __DIR__.'/../app/core/bootstrap.php';
require_role(['superadmin']);
require_once __DIR__.'/../app/core/layout.php';

$visibleSettings = [
    'app_name' => 'Uygulama adı',
    'app_timezone' => 'Saat dilimi',
    'terms_url' => 'Kullanım koşulları bağlantısı',
    'privacy_url' => 'Gizlilik politikası bağlantısı',
];
$notice = '';
$error = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    csrf_validate();
    $terms = trim((string)($_POST['terms_url'] ?? ''));
    $privacy = trim((string)($_POST['privacy_url'] ?? ''));
    foreach (['Kullanım koşulları' => $terms, 'Gizlilik politikası' => $privacy] as $label => $url) {
        if ($url !== '' && (!filter_var($url, FILTER_VALIDATE_URL) || strtolower((string)parse_url($url, PHP_URL_SCHEME)) !== 'https')) {
            $error = $label.' bağlantısı geçerli bir HTTPS adresi olmalı.';
            break;
        }
        if (strlen($url) > 2048) {
            $error = $label.' bağlantısı 2048 karakterden uzun olamaz.';
            break;
        }
    }
    if ($error === '') {
        $save = $pdo->prepare('INSERT INTO app_settings(setting_key,setting_value) VALUES(?,?) ON DUPLICATE KEY UPDATE setting_value=VALUES(setting_value)');
        $save->execute(['terms_url', $terms]);
        $save->execute(['privacy_url', $privacy]);
        audit_log('settings.legal_links.update', ['terms_configured' => $terms !== '', 'privacy_configured' => $privacy !== '']);
        $notice = 'Yasal bağlantılar kaydedildi.';
    }
}

$q = $pdo->prepare('SELECT setting_key,setting_value FROM app_settings WHERE setting_key IN (?,?,?,?)');
$q->execute(['app_name','app_timezone','terms_url','privacy_url']);
$values = [];
foreach ($q->fetchAll() as $row) $values[$row['setting_key']] = $row['setting_value'];

admin_header('Ayarlar');
?>
<?php if ($notice): ?><div class="success"><?=e($notice)?></div><?php endif; ?>
<?php if ($error): ?><div class="alert"><?=e($error)?></div><?php endif; ?>
<section class="panel">
    <h2>Uygulama ayarları</h2>
    <p>Genel uygulama bilgileri.</p>
    <div class="table-wrap">
        <table>
            <thead><tr><th>Ayar</th><th>Değer</th></tr></thead>
            <tbody>
            <?php foreach (['app_name'=>'Uygulama adı','app_timezone'=>'Saat dilimi'] as $key=>$label): ?>
                <tr><td><?=e($label)?></td><td><?=e($values[$key] ?? '')?></td></tr>
            <?php endforeach; ?>
            </tbody>
        </table>
    </div>
</section>
<section class="panel">
    <h2>Yasal sayfa bağlantıları</h2>
    <p>Kullanım koşulları ve gizlilik politikası adreslerini buradan yönet. Bağlantılar Android uygulamasına otomatik iletilir. Yalnızca HTTPS adresleri kabul edilir.</p>
    <form method="post" class="legal-links-form">
        <input type="hidden" name="_csrf" value="<?=e(csrf_token())?>">
        <label><span class="field-label">Kullanım koşulları (Terms of Use)</span>
            <input type="url" name="terms_url" maxlength="2048" value="<?=e($values['terms_url'] ?? '')?>" placeholder="https://mobilprof.store/viondate/terms" inputmode="url">
        </label>
        <label><span class="field-label">Gizlilik politikası (Privacy Policy)</span>
            <input type="url" name="privacy_url" maxlength="2048" value="<?=e($values['privacy_url'] ?? '')?>" placeholder="https://mobilprof.store/viondate/privacy" inputmode="url">
        </label>
        <button class="button" type="submit">Bağlantıları kaydet</button>
    </form>
</section>
<?php admin_footer(); ?>
