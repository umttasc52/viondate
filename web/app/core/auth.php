<?php
declare(strict_types=1);
require_once __DIR__.'/bootstrap.php';

function login_identity_hash(string $identity): string {
    return hash('sha256', mb_strtolower(trim($identity), 'UTF-8'));
}

function login_throttled(string $identity): bool {
    global $pdo;
    $ip = $pdo->prepare('SELECT COUNT(*) FROM login_attempts WHERE ip_hash=? AND attempted_at>NOW()-INTERVAL 15 MINUTE AND success=0');
    $ip->execute([ip_hash()]);
    if ((int)$ip->fetchColumn() >= 8) {
        return true;
    }

    $account = $pdo->prepare('SELECT COUNT(*) FROM login_attempts WHERE identity_hash=? AND attempted_at>NOW()-INTERVAL 15 MINUTE AND success=0');
    $account->execute([login_identity_hash($identity)]);
    return (int)$account->fetchColumn() >= 8;
}

function record_attempt(bool $ok, string $identity): void {
    global $pdo;
    $q = $pdo->prepare('INSERT INTO login_attempts(ip_hash,identity_hash,success,attempted_at) VALUES(?,?,?,NOW())');
    $q->execute([ip_hash(), login_identity_hash($identity), $ok ? 1 : 0]);

    // Eski kayıtları her istekte silmek yerine yaklaşık her 100 denemede bir temizle.
    if (random_int(1, 100) === 1) {
        $pdo->exec('DELETE FROM login_attempts WHERE attempted_at < NOW() - INTERVAL 2 DAY');
    }
}
