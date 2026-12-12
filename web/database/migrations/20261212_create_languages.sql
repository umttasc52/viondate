-- Viondate language management
-- Run once in phpMyAdmin against the Viondate database before using /admin/languages.php.
CREATE TABLE IF NOT EXISTS app_languages (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    language_code VARCHAR(16) NOT NULL,
    language_name VARCHAR(80) NOT NULL,
    native_name VARCHAR(80) NOT NULL,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    is_default TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_app_languages_code (language_code),
    INDEX idx_app_languages_active (is_active, language_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS app_translations (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    language_id BIGINT UNSIGNED NOT NULL,
    translation_key VARCHAR(190) NOT NULL,
    translation_value TEXT NOT NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_app_translation (language_id, translation_key),
    INDEX idx_app_translations_key (translation_key),
    CONSTRAINT fk_app_translations_language
        FOREIGN KEY (language_id) REFERENCES app_languages(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO app_languages (language_code, language_name, native_name, is_active, is_default)
VALUES ('en', 'English', 'English', 1, 1),
       ('tr', 'Turkish', 'Türkçe', 1, 0);
