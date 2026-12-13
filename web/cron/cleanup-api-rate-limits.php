<?php
declare(strict_types=1);

// Run daily from the hosting control panel (CLI only).
if (PHP_SAPI !== 'cli') {
    http_response_code(404);
    exit;
}

$lockPath = rtrim(sys_get_temp_dir(), DIRECTORY_SEPARATOR) . DIRECTORY_SEPARATOR . 'viondate-api-rate-cleanup.lock';
$lockHandle = fopen($lockPath, 'c');
if ($lockHandle === false || !flock($lockHandle, LOCK_EX | LOCK_NB)) {
    fwrite(STDERR, "Cleanup is already running.\n");
    exit(1);
}

try {
    require_once dirname(__DIR__) . '/app/core/bootstrap.php';

    $retentionDays = 30;
    $batchSize = 5000;
    $deleted = 0;
    $statement = $pdo->prepare(
        'DELETE FROM api_request_attempts
         WHERE attempted_at < DATE_SUB(NOW(), INTERVAL ' . $retentionDays . ' DAY)
         ORDER BY attempted_at ASC
         LIMIT ' . $batchSize
    );

    do {
        $statement->execute();
        $batchDeleted = $statement->rowCount();
        $deleted += $batchDeleted;
    } while ($batchDeleted === $batchSize);

    fwrite(STDOUT, sprintf(
        "API rate-limit cleanup complete. Deleted %d records older than %d days.\n",
        $deleted,
        $retentionDays
    ));
} catch (Throwable $e) {
    error_log('[Viondate] API rate-limit cleanup: ' . $e->getMessage());
    fwrite(STDERR, "API rate-limit cleanup failed. Check the server error log.\n");
    exit(1);
} finally {
    flock($lockHandle, LOCK_UN);
    fclose($lockHandle);
}
