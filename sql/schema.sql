-- TimeTrack Pro : database schema (MySQL 8+)
-- Run once:  mysql -u root -p < sql/schema.sql

CREATE DATABASE IF NOT EXISTS timetracker
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE timetracker;

-- 1) Accounts. Passwords are stored as salted SHA-256 hashes ("salt:hash").
CREATE TABLE IF NOT EXISTS users (
  user_id        INT AUTO_INCREMENT PRIMARY KEY,
  name           VARCHAR(100) NOT NULL,
  email          VARCHAR(150) NOT NULL UNIQUE,
  password_hash  VARCHAR(255) NOT NULL,
  role           ENUM('ADMIN','USER') NOT NULL DEFAULT 'USER',
  created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2) One row per block of work. Deleting a user removes their logs.
CREATE TABLE IF NOT EXISTS time_logs (
  log_id            INT AUTO_INCREMENT PRIMARY KEY,
  user_id           INT           NOT NULL,
  log_date          DATE          NOT NULL,
  start_time        TIME          NOT NULL,
  end_time          TIME          NOT NULL,
  hours             DECIMAL(5,2)  NOT NULL,
  task_description  VARCHAR(255)  NOT NULL,
  CONSTRAINT fk_log_user FOREIGN KEY (user_id)
    REFERENCES users(user_id) ON DELETE CASCADE,
  CONSTRAINT chk_log_times CHECK (end_time > start_time),
  INDEX idx_log_user_date (user_id, log_date)
);

-- 3) Organisation policy edited by the Admin (key/value rows).
CREATE TABLE IF NOT EXISTS system_settings (
  setting_key    VARCHAR(50)  PRIMARY KEY,
  setting_value  VARCHAR(100) NOT NULL
);

INSERT IGNORE INTO system_settings (setting_key, setting_value) VALUES
  ('work_start', '09:00'), ('work_end', '18:00'), ('daily_hours', '8.0'),
  ('break_start', '13:00'), ('break_minutes', '60');

-- 4) First administrator.  Login: admin@timetrack.com / admin123  (change it after the first sign-in)
INSERT IGNORE INTO users (name, email, password_hash, role) VALUES
  ('Administrator', 'admin@timetrack.com',
   'KavJz9fkJXZA0I+M13UQOg==:eRP++yPhJG35Ahhx0EV51rlcDXV4rODRuds/VsFkjeA=', 'ADMIN');
