<?php
declare(strict_types=1);

/**
 * Rate limits for public/mobile API endpoints. Kept separate from admin login_attempts.
 * Returns true when the request is over the configured limit.
 */
function viondate_api_rate_limited(string $endpoint, int $limit, int $windowMinutes, ?string $identityHash = null, bool $record = true): bool {
    global $pdo;
    if ($limit < 1 || $windowMinutes < 1) {
        throw new InvalidArgumentException('Invalid API rate limit configuration');
    }

    $ip = ip_hash();
    $lockName = 'viondate-rate-' . substr(hash('sha256', $endpoint . '|' . $ip), 0, 48);
    $lock = $pdo->prepare('SELECT GET_LOCK(?, 3)');
    $lock->execute([$lockName]);
    if ((int)$lock->fetchColumn() !== 1) {
        throw new RuntimeException('Could not acquire API rate-limit lock');
    }

    try {
        $sql = 'SELECT COUNT(*) FROM api_request_attempts WHERE endpoint=? AND attempted_at >= DATE_SUB(NOW(), INTERVAL ' . (int)$windowMinutes . ' MINUTE) AND (ip_hash=?';
        $params = [$endpoint, $ip];
        if ($identityHash !== null) {
            $sql .= ' OR identity_hash=?';
            $params[] = $identityHash;
        }
        $sql .= ')';
        $query = $pdo->prepare($sql);
        $query->execute($params);
        $limited = (int)$query->fetchColumn() >= $limit;

        if (!$limited && $record) {
            $insert = $pdo->prepare('INSERT INTO api_request_attempts(endpoint,ip_hash,identity_hash,attempted_at) VALUES(?,?,?,NOW())');
            $insert->execute([$endpoint, $ip, $identityHash]);
        }
        return $limited;
    } finally {
        $release = $pdo->prepare('SELECT RELEASE_LOCK(?)');
        $release->execute([$lockName]);
    }
}

function viondate_record_api_attempt(string $endpoint, ?string $identityHash = null): void {
    global $pdo;
    $q = $pdo->prepare('INSERT INTO api_request_attempts(endpoint,ip_hash,identity_hash,attempted_at) VALUES(?,?,?,NOW())');
    $q->execute([$endpoint, ip_hash(), $identityHash]);
}

/**
 * Opportunistic daily cleanup. It runs at most once per day when the API receives
 * traffic, while the CLI script can also be scheduled for quiet installations.
 */
function viondate_api_cleanup_stale_attempts(): void {
    global $pdo;
    $stampPath = rtrim(sys_get_temp_dir(), DIRECTORY_SEPARATOR)
        . DIRECTORY_SEPARATOR . 'viondate-api-rate-cleanup-last-run';
    $lockPath = $stampPath . '.lock';
    $handle = @fopen($lockPath, 'c');
    if ($handle === false || !@flock($handle, LOCK_EX | LOCK_NB)) {
        if (is_resource($handle)) fclose($handle);
        return;
    }

    try {
        clearstatcache(true, $stampPath);
        if (is_file($stampPath) && (time() - (int)@filemtime($stampPath)) < 86400) {
            return;
        }

        $statement = $pdo->prepare(
            'DELETE FROM api_request_attempts
             WHERE attempted_at < DATE_SUB(NOW(), INTERVAL 30 DAY)
             ORDER BY attempted_at ASC
             LIMIT 5000'
        );
        do {
            $statement->execute();
            $deleted = $statement->rowCount();
        } while ($deleted === 5000);

        @touch($stampPath);
    } catch (Throwable $e) {
        error_log('[Viondate] API rate-limit automatic cleanup: ' . $e->getMessage());
    } finally {
        flock($handle, LOCK_UN);
        fclose($handle);
    }
}
