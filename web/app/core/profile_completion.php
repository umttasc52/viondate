<?php
declare(strict_types=1);

/**
 * Keep the persisted completion flag in sync with the same six checks used by
 * the Android profile completion indicator.
 */
function viondate_refresh_profile_completion(PDO $pdo, int $userId): bool {
    if ($userId < 1) {
        throw new InvalidArgumentException('Invalid profile user ID');
    }

    $query = $pdo->prepare("
        SELECT CASE WHEN
            CHAR_LENGTH(TRIM(p.first_name)) >= 2
            AND CHAR_LENGTH(TRIM(p.last_name)) >= 2
            AND COALESCE(TRIM(p.bio), '') <> ''
            AND COALESCE(TRIM(p.gender), '') <> ''
            AND COALESCE(TRIM(p.country_code), '') <> ''
            AND COALESCE(TRIM(p.city_name), '') <> ''
            AND (SELECT COUNT(*) FROM user_photos ph
                 WHERE ph.user_id = p.user_id AND ph.slot BETWEEN 1 AND 4) >= 2
            AND (SELECT COUNT(*) FROM user_hobbies uh
                 JOIN hobbies h ON h.id = uh.hobby_id AND h.is_active = 1
                 WHERE uh.user_id = p.user_id) >= 2
        THEN 1 ELSE 0 END
        FROM user_profiles p
        WHERE p.user_id = ?
        LIMIT 1
    ");
    $query->execute([$userId]);
    $completed = (bool)$query->fetchColumn();

    $update = $pdo->prepare('UPDATE user_profiles SET profile_completed=? WHERE user_id=?');
    $update->execute([$completed ? 1 : 0, $userId]);

    return $completed;
}
