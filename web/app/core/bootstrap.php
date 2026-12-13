<?php
declare(strict_types=1);
$local=dirname(__DIR__).'/config/local.php';$config=is_file($local)?require $local:[];
$env=static function(string $k,?string $d=null):?string{$v=getenv($k);return($v===false||$v==='')?$d:$v;};
$db=$config['db']??[];$host=(string)($db['host']??$env('DB_HOST','localhost'));$name=(string)($db['name']??$env('DB_NAME',''));$user=(string)($db['user']??$env('DB_USER',''));$pass=(string)($db['pass']??$env('DB_PASS',''));
if($name===''||$user===''){http_response_code(503);exit('Viondate yapılandırılmamış. app/config/local.php dosyasını oluşturun.');}
date_default_timezone_set((string)($config['app']['timezone']??'Europe/Istanbul'));ini_set('display_errors','0');ini_set('log_errors','1');ini_set('error_log',dirname(__DIR__,2).'/error/error_log');error_reporting(E_ALL);
// Yönetim paneli ve oturum içeren yanıtlar tarayıcı/paylaşımlı önbelleğe alınmasın.
header('Cache-Control: no-store, private');
/* Kurulum dizinini URL'den algıla: ör. /viondate/admin/setup.php -> /viondate */
$script=str_replace('\\','/',(string)($_SERVER['SCRIPT_NAME']??'/'));
$base='';
foreach(['/admin/','/api/'] as $marker){$pos=strpos($script,$marker);if($pos!==false){$base=substr($script,0,$pos);break;}}
if($base===''&&!str_ends_with($script,'/index.php')){$base=rtrim(dirname($script),'/');}
elseif($base===''&&str_ends_with($script,'/index.php')){$base=rtrim(dirname($script),'/');}
if($base==='/'||$base==='.')$base='';
define('APP_BASE_PATH',$base);
function app_url(string $path=''):string{return APP_BASE_PATH.'/'.ltrim($path,'/');}
$https=(!empty($_SERVER['HTTPS'])&&$_SERVER['HTTPS']!=='off')||($_SERVER['HTTP_X_FORWARDED_PROTO']??'')==='https';
if(session_status()!==PHP_SESSION_ACTIVE){ini_set('session.use_strict_mode','1');ini_set('session.use_only_cookies','1');session_name('VIONDATE_ADMIN');session_set_cookie_params(['lifetime'=>0,'path'=>APP_BASE_PATH===''?'/':APP_BASE_PATH,'secure'=>$https,'httponly'=>true,'samesite'=>'Strict']);session_start();}
try{$pdo=new PDO("mysql:host={$host};dbname={$name};charset=utf8mb4",$user,$pass,[PDO::ATTR_ERRMODE=>PDO::ERRMODE_EXCEPTION,PDO::ATTR_DEFAULT_FETCH_MODE=>PDO::FETCH_ASSOC,PDO::ATTR_EMULATE_PREPARES=>false]);}catch(Throwable $e){error_log('[Viondate] DB: '.$e->getMessage());http_response_code(503);exit('Veritabanı bağlantısı kullanılamıyor.');}
function e(?string $v):string{return htmlspecialchars((string)$v,ENT_QUOTES|ENT_SUBSTITUTE,'UTF-8');}
function ip_hash():string{return hash_hmac('sha256',(string)($_SERVER['REMOTE_ADDR']??'unknown'),(string)($_SERVER['HTTP_HOST']??'viondate'));}
function csrf_token():string{if(empty($_SESSION['_csrf']))$_SESSION['_csrf']=bin2hex(random_bytes(32));return(string)$_SESSION['_csrf'];}
function csrf_validate():void{$a=(string)($_POST['_csrf']??'');$b=(string)($_SESSION['_csrf']??'');if($a===''||$b===''||!hash_equals($b,$a)){http_response_code(419);exit('CSRF doğrulaması başarısız.');}}
function require_admin():void{global $pdo;if(empty($_SESSION['admin_id'])){header('Location: '.app_url('/admin/login.php'));exit;}$q=$pdo->prepare('SELECT id,username,email,role,is_active FROM admin_users WHERE id=? LIMIT 1');$q->execute([(int)$_SESSION['admin_id']]);$a=$q->fetch();if(!$a||(int)$a['is_active']!==1){$_SESSION=[];session_regenerate_id(true);header('Location: '.app_url('/admin/login.php?expired=1'));exit;}$_SESSION['admin_role']=$a['role'];$GLOBALS['current_admin']=$a;}
function require_role(array $roles):void{require_admin();if(!in_array((string)$_SESSION['admin_role'],$roles,true)){http_response_code(403);exit('Yetkiniz yok.');}}
function audit_log(string $action,array $details=[]):void{global $pdo;try{$q=$pdo->prepare('INSERT INTO audit_logs(admin_id,action,details_json,ip_hash,created_at) VALUES(?,?,?,?,NOW())');$q->execute([$_SESSION['admin_id']??null,$action,json_encode($details,JSON_UNESCAPED_UNICODE),ip_hash()]);}catch(Throwable $e){error_log('[Viondate] audit: '.$e->getMessage());}}
