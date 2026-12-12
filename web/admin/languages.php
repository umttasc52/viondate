<?php
declare(strict_types=1);
require_once __DIR__.'/../app/core/bootstrap.php';
require_role(['superadmin']);
require_once __DIR__.'/../app/core/layout.php';

$ready = true;
try {
    $pdo->query('SELECT 1 FROM app_languages LIMIT 1');
    $pdo->query('SELECT 1 FROM app_translations LIMIT 1');
} catch (Throwable $e) {
    $ready = false;
}
$notice = '';
$error = '';
if (!$ready) {
    admin_header('Dil Yönetimi');
    ?>
    <section class="panel">
        <h2>Dil tabloları henüz kurulmadı</h2>
        <p>Önce <code>web/database/migrations/20261212_create_languages.sql</code> dosyasını phpMyAdmin üzerinden Viondate veritabanında bir kez çalıştır. Ardından bu sayfayı yenile.</p>
    </section>
    <?php admin_footer(); exit;
}

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    csrf_validate();
    $action = (string)($_POST['action'] ?? '');
    try {
        if ($action === 'add_language') {
            $code = strtolower(trim((string)($_POST['language_code'] ?? '')));
            $name = trim((string)($_POST['language_name'] ?? ''));
            $native = trim((string)($_POST['native_name'] ?? ''));
            if (!preg_match('/^[a-z]{2,3}(?:-[a-z0-9]{2,8})*$/', $code)) {
                throw new RuntimeException('Dil kodu geçersiz. Örnek: es, de, pt-br.');
            }
            if ($name === '' || mb_strlen($name) > 80 || $native === '' || mb_strlen($native) > 80) {
                throw new RuntimeException('Dil adı ve yerel adı 1–80 karakter olmalı.');
            }
            $q = $pdo->prepare('INSERT INTO app_languages(language_code,language_name,native_name,is_active,is_default) VALUES(?,?,?,1,0)');
            $q->execute([$code, $name, $native]);
            audit_log('language.create', ['code' => $code]);
            header('Location: '.app_url('/admin/languages.php?added=1')); exit;
        }
        if ($action === 'toggle_language') {
            $id = (int)($_POST['language_id'] ?? 0);
            $q = $pdo->prepare('SELECT language_code,is_default,is_active FROM app_languages WHERE id=?');
            $q->execute([$id]); $language = $q->fetch();
            if (!$language) throw new RuntimeException('Dil bulunamadı.');
            if ((int)$language['is_default'] === 1 && (int)$language['is_active'] === 1) {
                throw new RuntimeException('Varsayılan İngilizce dili kapatılamaz.');
            }
            $next = (int)$language['is_active'] === 1 ? 0 : 1;
            $q = $pdo->prepare('UPDATE app_languages SET is_active=? WHERE id=?');
            $q->execute([$next, $id]);
            audit_log('language.toggle', ['code' => $language['language_code'], 'active' => $next]);
            header('Location: '.app_url('/admin/languages.php?updated=1')); exit;
        }
        if ($action === 'save_translation') {
            $id = (int)($_POST['language_id'] ?? 0);
            $key = trim((string)($_POST['translation_key'] ?? ''));
            $value = trim((string)($_POST['translation_value'] ?? ''));
            if (!preg_match('/^[a-zA-Z][a-zA-Z0-9_.-]{0,189}$/', $key)) {
                throw new RuntimeException('Çeviri anahtarı geçersiz. Örnek: welcome.title');
            }
            if (mb_strlen($value) > 10000) throw new RuntimeException('Çeviri metni en fazla 10.000 karakter olabilir.');
            $q = $pdo->prepare('SELECT language_code FROM app_languages WHERE id=?');
            $q->execute([$id]); $language = $q->fetch();
            if (!$language) throw new RuntimeException('Dil bulunamadı.');
            $q = $pdo->prepare('INSERT INTO app_translations(language_id,translation_key,translation_value) VALUES(?,?,?) ON DUPLICATE KEY UPDATE translation_value=VALUES(translation_value)');
            $q->execute([$id, $key, $value]);
            audit_log('translation.save', ['code' => $language['language_code'], 'key' => $key]);
            header('Location: '.app_url('/admin/languages.php?language='.$id.'&saved=1#translations')); exit;
        }
        throw new RuntimeException('Bilinmeyen işlem.');
    } catch (PDOException $e) {
        if ((string)$e->getCode() === '23000') $error = 'Bu dil kodu zaten kayıtlı.';
        else { error_log('[Viondate] language admin: '.$e->getMessage()); $error = 'İşlem kaydedilemedi.'; }
    } catch (RuntimeException $e) {
        $error = $e->getMessage();
    }
}

$languages = $pdo->query('SELECT l.id,l.language_code,l.language_name,l.native_name,l.is_active,l.is_default,(SELECT COUNT(*) FROM app_translations t WHERE t.language_id=l.id) AS translation_count FROM app_languages l ORDER BY l.is_default DESC,l.language_name')->fetchAll();
$selectedId = (int)($_GET['language'] ?? ($languages[0]['id'] ?? 0));
$selected = null;
foreach ($languages as $language) if ((int)$language['id'] === $selectedId) $selected = $language;
if (!$selected && $languages) { $selected = $languages[0]; $selectedId = (int)$selected['id']; }
$translations = [];
if ($selected) {
    $q = $pdo->prepare('SELECT translation_key,translation_value,updated_at FROM app_translations WHERE language_id=? ORDER BY translation_key LIMIT 500');
    $q->execute([$selectedId]); $translations = $q->fetchAll();
}
if (isset($_GET['added'])) $notice = 'Yeni dil eklendi.';
elseif (isset($_GET['updated'])) $notice = 'Dil durumu güncellendi.';
elseif (isset($_GET['saved'])) $notice = 'Çeviri kaydedildi.';

admin_header('Dil Yönetimi');
?>
<?php if ($notice): ?><div class="success"><?=e($notice)?></div><?php endif; ?>
<?php if ($error): ?><div class="alert"><?=e($error)?></div><?php endif; ?>
<section class="panel">
    <div class="section-title"><div><span class="eyebrow">LOCALIZATION</span><h2>Uygulama dilleri</h2></div><span class="pill"><?=count($languages)?> dil</span></div>
    <p>Uygulamada kullanılabilecek dilleri ekle, etkinleştir veya devre dışı bırak. İngilizce varsayılan dildir ve kapatılamaz.</p>
    <div class="table-wrap"><table><thead><tr><th>Kod</th><th>Dil</th><th>Yerel adı</th><th>Çeviri</th><th>Durum</th><th>İşlem</th></tr></thead><tbody>
    <?php foreach ($languages as $language): ?>
        <tr>
            <td><code><?=e($language['language_code'])?></code></td><td><?=e($language['language_name'])?> <?=((int)$language['is_default']===1)?'<span class="pill">Varsayılan</span>':''?></td><td><?=e($language['native_name'])?></td><td><?=number_format((int)$language['translation_count'])?></td>
            <td><?=((int)$language['is_active']===1)?'<span class="security-state">● Aktif</span>':'<span class="muted">Pasif</span>'?></td>
            <td class="language-actions">
                <a class="admin-action-link" href="<?=e(app_url('/admin/languages.php?language='.(int)$language['id'].'#translations'))?>">Çeviriler</a>
                <?php if ((int)$language['is_default']!==1): ?>
                <form method="post"><input type="hidden" name="_csrf" value="<?=e(csrf_token())?>"><input type="hidden" name="action" value="toggle_language"><input type="hidden" name="language_id" value="<?=(int)$language['id']?>"><button class="admin-action-button" type="submit"><?=((int)$language['is_active']===1)?'Pasifleştir':'Etkinleştir'?></button></form>
                <?php endif; ?>
            </td>
        </tr>
    <?php endforeach; ?>
    </tbody></table></div>
</section>
<section class="panel">
    <h2>Yeni dil ekle</h2>
    <p>ISO dil kodu kullan. Bölgesel dil için <code>pt-br</code> veya <code>en-gb</code> gibi kodlar girebilirsin.</p>
    <form method="post" class="language-create-form">
        <input type="hidden" name="_csrf" value="<?=e(csrf_token())?>"><input type="hidden" name="action" value="add_language">
        <label><span class="field-label">Dil kodu</span><input name="language_code" maxlength="16" placeholder="es" pattern="[a-zA-Z]{2,3}(-[a-zA-Z0-9]{2,8})?" required></label>
        <label><span class="field-label">Dil adı</span><input name="language_name" maxlength="80" placeholder="Spanish" required></label>
        <label><span class="field-label">Yerel adı</span><input name="native_name" maxlength="80" placeholder="Español" required></label>
        <button class="button language-submit" type="submit">+ Dil ekle</button>
    </form>
</section>
<?php if ($selected): ?>
<section class="panel" id="translations">
    <div class="section-title"><div><span class="eyebrow">TRANSLATION EDITOR</span><h2><?=e($selected['native_name'])?> çevirileri</h2></div><span class="pill"><?=count($translations)?> / 500</span></div>
    <p>Çeviri anahtarları tüm dillerde aynı olmalı. Önce İngilizce anahtarları oluştur, sonra diğer dillerde aynı anahtarı kullan.</p>
    <form method="post" class="translation-create-form">
        <input type="hidden" name="_csrf" value="<?=e(csrf_token())?>"><input type="hidden" name="action" value="save_translation"><input type="hidden" name="language_id" value="<?=$selectedId?>">
        <label><span class="field-label">Çeviri anahtarı</span><input name="translation_key" maxlength="190" placeholder="welcome.title" required></label>
        <label><span class="field-label">Çeviri metni</span><textarea name="translation_value" rows="2" maxlength="10000" placeholder="Welcome to Viondate" required></textarea></label>
        <button class="button" type="submit">Çeviriyi kaydet</button>
    </form>
    <?php if ($translations): ?><div class="translation-list">
    <?php foreach ($translations as $translation): ?>
        <form method="post" class="translation-row">
            <input type="hidden" name="_csrf" value="<?=e(csrf_token())?>"><input type="hidden" name="action" value="save_translation"><input type="hidden" name="language_id" value="<?=$selectedId?>"><input type="hidden" name="translation_key" value="<?=e($translation['translation_key'])?>">
            <div><strong><?=e($translation['translation_key'])?></strong><small>Son güncelleme: <?=e($translation['updated_at'])?></small></div>
            <textarea name="translation_value" rows="2" maxlength="10000" required><?=e($translation['translation_value'])?></textarea>
            <button class="admin-action-button" type="submit">Kaydet</button>
        </form>
    <?php endforeach; ?>
    </div><?php else: ?><p class="empty">Bu dil için henüz çeviri girilmedi.</p><?php endif; ?>
</section>
<?php endif; ?>
<?php admin_footer(); ?>
