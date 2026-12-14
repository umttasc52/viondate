CREATE TABLE IF NOT EXISTS match_queue (
 user_id BIGINT UNSIGNED NOT NULL PRIMARY KEY,
 status ENUM('waiting','matched') NOT NULL DEFAULT 'waiting',
 match_id BIGINT UNSIGNED NULL,
 gender_filter ENUM('female','male','any') NOT NULL DEFAULT 'any',
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 INDEX idx_match_queue_waiting(status,updated_at),
 CONSTRAINT fk_match_queue_user FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
