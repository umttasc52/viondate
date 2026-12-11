<?php
declare(strict_types=1);require_once __DIR__.'/bootstrap.php';
function login_throttled():bool{global $pdo;$q=$pdo->prepare('SELECT COUNT(*) FROM login_attempts WHERE ip_hash=? AND attempted_at>NOW()-INTERVAL 15 MINUTE AND success=0');$q->execute([ip_hash()]);return(int)$q->fetchColumn()>=8;}
function record_attempt(bool $ok,string $identity):void{global $pdo;$q=$pdo->prepare('INSERT INTO login_attempts(ip_hash,identity_hash,success,attempted_at) VALUES(?,?,?,NOW())');$q->execute([ip_hash(),hash('sha256',mb_strtolower($identity)),$ok?1:0]);$pdo->exec('DELETE FROM login_attempts WHERE attempted_at< NOW()-INTERVAL 2 DAY');}
