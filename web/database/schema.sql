SET NAMES utf8mb4;
CREATE TABLE IF NOT EXISTS app_settings(id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,setting_key VARCHAR(100) NOT NULL UNIQUE,setting_value TEXT NOT NULL,updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
INSERT IGNORE INTO app_settings(setting_key,setting_value) VALUES('admin_setup_complete','0'),('app_name','Viondate'),('app_timezone','Europe/Istanbul');
CREATE TABLE IF NOT EXISTS admin_users(id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,username VARCHAR(32) NOT NULL UNIQUE,email VARCHAR(190) NOT NULL UNIQUE,password_hash VARCHAR(255) NOT NULL,role ENUM('superadmin','support','moderator') NOT NULL DEFAULT 'support',is_active TINYINT(1) NOT NULL DEFAULT 1,created_at DATETIME NOT NULL,last_login_at DATETIME NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE IF NOT EXISTS login_attempts(id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,ip_hash CHAR(64) NOT NULL,identity_hash CHAR(64) NOT NULL,success TINYINT(1) NOT NULL DEFAULT 0,attempted_at DATETIME NOT NULL,INDEX idx_login_ip_time(ip_hash,attempted_at),INDEX idx_login_identity_time(identity_hash,attempted_at)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE IF NOT EXISTS audit_logs(id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,admin_id BIGINT UNSIGNED NULL,action VARCHAR(100) NOT NULL,details_json JSON NULL,ip_hash CHAR(64) NOT NULL,created_at DATETIME NOT NULL,INDEX idx_audit_admin_time(admin_id,created_at),INDEX idx_audit_action_time(action,created_at),CONSTRAINT fk_audit_admin FOREIGN KEY(admin_id) REFERENCES admin_users(id) ON DELETE SET NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE IF NOT EXISTS users(id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,username VARCHAR(32) NOT NULL UNIQUE,email VARCHAR(190) NOT NULL UNIQUE,password_hash VARCHAR(255) NOT NULL,status ENUM('active','suspended','deleted') NOT NULL DEFAULT 'active',created_at DATETIME NOT NULL,INDEX idx_users_status_created(status,created_at)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE IF NOT EXISTS reports(id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,reporter_user_id BIGINT UNSIGNED NOT NULL,reported_user_id BIGINT UNSIGNED NOT NULL,reason VARCHAR(500) NOT NULL,status ENUM('open','reviewing','resolved','dismissed') NOT NULL DEFAULT 'open',created_at DATETIME NOT NULL,INDEX idx_reports_status_created(status,created_at)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE IF NOT EXISTS matches(id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,user_one_id BIGINT UNSIGNED NOT NULL,user_two_id BIGINT UNSIGNED NOT NULL,status ENUM('active','ended','blocked') NOT NULL DEFAULT 'active',created_at DATETIME NOT NULL,INDEX idx_matches_created(created_at)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS app_languages (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 language_code VARCHAR(16) NOT NULL,
 language_name VARCHAR(80) NOT NULL,
 native_name VARCHAR(80) NOT NULL,
 is_active TINYINT(1) NOT NULL DEFAULT 1,
 is_default TINYINT(1) NOT NULL DEFAULT 0,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 UNIQUE KEY uq_app_languages_code(language_code),
 INDEX idx_app_languages_active(is_active,language_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE IF NOT EXISTS app_translations (
 id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 language_id BIGINT UNSIGNED NOT NULL,
 translation_key VARCHAR(190) NOT NULL,
 translation_value TEXT NOT NULL,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 UNIQUE KEY uq_app_translation(language_id,translation_key),
 INDEX idx_app_translations_key(translation_key),
 CONSTRAINT fk_app_translations_language FOREIGN KEY(language_id) REFERENCES app_languages(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
INSERT IGNORE INTO app_languages(language_code,language_name,native_name,is_active,is_default)
VALUES('en','English','English',1,1),('tr','Turkish','Türkçe',1,0);
