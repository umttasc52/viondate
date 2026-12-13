<?php
declare(strict_types=1);
require_once __DIR__.'/../app/core/bootstrap.php';require_admin();require_once __DIR__.'/../app/core/layout.php';
$error='';$success='';
if($_SERVER['REQUEST_METHOD']==='POST'){
 csrf_validate();$current=(string)($_POST['current_password']??'');$new=(string)($_POST['new_password']??'');$confirm=(string)($_POST['confirm_password']??'');
 $q=$pdo->prepare('SELECT password_hash FROM admin_users WHERE id=? LIMIT 1');$q->execute([(int)$_SESSION['admin_id']]);$hash=(string)$q->fetchColumn();
 if(!password_verify($current,$hash))$error='Mevcut şifre hatalı.';
 elseif(strlen($new)<14||!preg_match('/[A-Z]/',$new)||!preg_match('/[a-z]/',$new)||!preg_match('/[0-9]/',$new)||!preg_match('/[^a-zA-Z0-9]/',$new))$error='Yeni şifre en az 14 karakter; büyük/küçük harf, rakam ve özel karakter içermeli.';
 elseif(!hash_equals($new,$confirm))$error='Yeni şifre tekrarı eşleşmiyor.';
 elseif(password_verify($new,$hash))$error='Yeni şifre mevcut şifrenle aynı olamaz.';
 else{$q=$pdo->prepare('UPDATE admin_users SET password_hash=? WHERE id=?');$q->execute([password_hash($new,PASSWORD_DEFAULT),(int)$_SESSION['admin_id']]);session_regenerate_id(true);unset($_SESSION['_csrf']);audit_log('admin.password_changed');$success='Şifre başarıyla güncellendi.';}
}
admin_header('Şifre Değiştir');?>
<section class="panel password-panel"><h2>Yönetici şifresi</h2><p>Mevcut şifreni doğrula ve yeni bir şifre belirle.</p>
<?php if($error!==''):?><div class="alert"><?=e($error)?></div><?php endif;?><?php if($success!==''):?><div class="success"><?=e($success)?></div><?php endif;?>
<form method="post" class="password-form" autocomplete="off"><input type="hidden" name="_csrf" value="<?=e(csrf_token())?>">
<label>Mevcut şifre<input type="password" name="current_password" required autocomplete="current-password"></label>
<label>Yeni şifre<input type="password" name="new_password" required minlength="14" autocomplete="new-password"><small>En az 14 karakter; büyük/küçük harf, rakam ve özel karakter.</small></label>
<label>Yeni şifre tekrar<input type="password" name="confirm_password" required minlength="14" autocomplete="new-password"></label>
<button class="button">Şifreyi güncelle</button></form></section><?php admin_footer();?>
