<?php
declare(strict_types=1);

function viondate_remove_directory_tree(string $directory): bool {
    if (is_link($directory)) return @unlink($directory);
    if (!is_dir($directory)) return !file_exists($directory);
    $items = scandir($directory);
    if ($items === false) return false;
    $ok = true;
    foreach ($items as $item) {
        if ($item === '.' || $item === '..') continue;
        $path = $directory . DIRECTORY_SEPARATOR . $item;
        if (is_dir($path) && !is_link($path)) {
            if (!viondate_remove_directory_tree($path)) $ok = false;
        } elseif (!@unlink($path)) {
            $ok = false;
        }
    }
    return @rmdir($directory) && $ok;
}

/**
 * Stage private user photo directories while the account DB transaction is open.
 * The storage path is denied by web/.htaccess.
 */
function viondate_stage_profile_photo_cleanup(int $userId): array {
    if ($userId < 1) throw new InvalidArgumentException('Invalid user ID');
    $webRoot = dirname(__DIR__, 2);
    $privateRoot = $webRoot . '/storage/profile-cleanup';
    if (!is_dir($privateRoot) && !mkdir($privateRoot, 0750, true) && !is_dir($privateRoot)) {
        throw new RuntimeException('Could not create private photo cleanup directory');
    }

    $sources = [
        $webRoot . '/storage/profile-photos/' . $userId,
    ];
    $staged = [];
    try {
        foreach (array_unique($sources) as $source) {
            if (!file_exists($source) && !is_link($source)) continue;
            $destination = $privateRoot . '/' . $userId . '-' . bin2hex(random_bytes(8));
            if (!@rename($source, $destination)) {
                throw new RuntimeException('Could not move profile photos out of public storage');
            }
            $staged[] = ['source' => $source, 'staged' => $destination];
        }
        return $staged;
    } catch (Throwable $e) {
        viondate_restore_profile_photo_cleanup($staged);
        throw $e;
    }
}

function viondate_restore_profile_photo_cleanup(array $staged): void {
    foreach (array_reverse($staged) as $item) {
        $source = (string)($item['source'] ?? '');
        $private = (string)($item['staged'] ?? '');
        if ($source !== '' && $private !== '' && (file_exists($private) || is_link($private))) {
            $parent = dirname($source);
            if (!is_dir($parent)) @mkdir($parent, 0750, true);
            if (!@rename($private, $source)) {
                error_log('[Viondate] Could not restore staged profile photo directory: ' . $private);
            }
        }
    }
}

function viondate_finalize_profile_photo_cleanup(array $staged): bool {
    $ok = true;
    foreach ($staged as $item) {
        $private = (string)($item['staged'] ?? '');
        if ($private !== '' && !viondate_remove_directory_tree($private)) {
            $ok = false;
            error_log('[Viondate] Profile photo cleanup pending in private storage: ' . $private);
        }
    }
    return $ok;
}
