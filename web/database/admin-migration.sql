-- AraçBaşı admin role migration
-- Run once in phpMyAdmin after creating your normal user account.
ALTER TABLE users
  ADD COLUMN role ENUM('user','admin') NOT NULL DEFAULT 'user' AFTER status,
  ADD KEY idx_users_role (role);
