<?php
declare(strict_types=1);
require_once __DIR__.'/../app/core/bootstrap.php';
require_role(['superadmin']);
require_once __DIR__.'/../app/core/layout.php';

$notice = '';
$error = '';
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    csrf_validate();
    $action = (string)($_POST['action'] ?? '');
    try {
        if ($action === 'add') {
            $name = trim((string)($_POST['name'] ?? ''));
            $icon = trim((string)($_POST['icon'] ?? ''));
            if ($name === '' || mb_strlen($name) > 60) throw new RuntimeException('Hobi adı 1–60 karakter olmalı.');
            if (mb_strlen($icon) > 12) throw new RuntimeException('İkon alanı en fazla 12 karakter olabilir.');
            $slug = strtolower(trim((string)preg_replace('/[^a-zA-Z0-9]+/', '-', iconv('UTF-8','ASCII//TRANSLIT//IGNORE',$name)), '-'));
            if ($slug === '') $slug = 'hobby-' . bin2hex(random_bytes(4));
            $q = $pdo->prepare('INSERT INTO hobbies(slug,name,icon,sort_order,is_active) VALUES(?,?,?,(SELECT COALESCE(MAX(sort_order),0)+1 FROM (SELECT sort_order FROM hobbies) h),1)');
            $q->execute([$slug,$name,$icon !== '' ? $icon : null]);
            audit_log('hobbies.create', ['hobby_id'=>(int)$pdo->lastInsertId(),'name'=>$name]);
            $notice = 'Hobi eklendi.';
        } elseif ($action === 'toggle') {
            $id = (int)($_POST['hobby_id'] ?? 0);
            $q = $pdo->prepare('UPDATE hobbies SET is_active=IF(is_active=1,0,1) WHERE id=?');
            $q->execute([$id]);
            if (!$q->rowCount()) throw new RuntimeException('Hobi bulunamadı veya değişiklik yapılmadı.');
            audit_log('hobbies.toggle', ['hobby_id'=>$id]);
            $notice = 'Hobi durumu güncellendi.';
        } else {
            throw new RuntimeException('Geçersiz işlem.');
        }
    } catch (PDOException $e) {
        $error = (string)$e->getCode() === '23000' ? 'Bu hobi zaten kayıtlı.' : 'İşlem kaydedilemedi.';
        error_log('[Viondate] admin hobbies: '.$e->getMessage());
    } catch (Throwable $e) { $error = $e->getMessage(); }
}
$items = $pdo->query("SELECT h.id,h.name,h.slug,h.icon,h.is_active,h.sort_order,COUNT(uh.user_id) AS usage_count FROM hobbies h LEFT JOIN user_hobbies uh ON uh.hobby_id=h.id GROUP BY h.id ORDER BY h.sort_order,h.name")->fetchAll();
admin_header('Hobi Yönetimi');
?>
<?php if ($notice): ?><div class="success"><?=e($notice)?></div><?php endif; ?>
<?php if ($error): ?><div class="alert"><?=e($error)?></div><?php endif; ?>
<section class="panel">
 <h2>Yeni hobi ekle</h2>
 <p>Eklediğin aktif hobiler mobil uygulamadaki profil düzenleme ekranında seçenek olarak görünür.</p>
 <form method="post" class="legal-links-form">
  <input type="hidden" name="_csrf" value="<?=e(csrf_token())?>">
  <input type="hidden" name="action" value="add">
  <label><span class="field-label">Hobi adı (İngilizce)</span><input name="name" maxlength="60" required placeholder="Photography"></label>
  <label><span class="field-label">İkon (isteğe bağlı emoji)</span><input name="icon" maxlength="12" placeholder="📷"></label>
  <button class="button" type="submit">Hobi ekle</button>
 </form>
</section>
<section class="panel">
 <h2>Hobiler</h2>
 <p>Pasife alınan hobiler yeni seçimlerde görünmez. Daha önce seçmiş kullanıcıların kayıtları korunur.</p>
 <div class="table-wrap"><table><thead><tr><th>Hobi</th><th>Slug</th><th>Kullanım</th><th>Durum</th><th>İşlem</th></tr></thead><tbody>
 <?php foreach ($items as $item): ?><tr>
  <td><?=e(trim((string)$item['icon'].' '.(string)$item['name']))?></td><td><?=e($item['slug'])?></td><td><?=number_format((int)$item['usage_count'])?></td>
  <td><span class="pill"><?=((int)$item['is_active']===1)?'Aktif':'Pasif'?></span></td>
  <td><form method="post"><input type="hidden" name="_csrf" value="<?=e(csrf_token())?>"><input type="hidden" name="action" value="toggle"><input type="hidden" name="hobby_id" value="<?=(int)$item['id']?>"><button class="button" type="submit"><?=((int)$item['is_active']===1)?'Pasife al':'Aktifleştir'?></button></form></td>
 </tr><?php endforeach; ?>
 <?php if (!$items): ?><tr><td colspan="5">Henüz hobi eklenmemiş.</td></tr><?php endif; ?>
 </tbody></table></div>
</section>
<?php admin_footer(); ?>
