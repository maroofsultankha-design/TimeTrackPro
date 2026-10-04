-- TimeTrack Pro : database schema (MySQL 8+)
-- Run once:  mysql -u root -p < sql/schema.sql

CREATE DATABASE IF NOT EXISTS timetracker
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE timetracker;

-- 1) Application users (passwords are stored as salted SHA-256 hashes)
CREATE TABLE IF NOT EXISTS users (
  user_id        INT AUTO_INCREMENT PRIMARY KEY,
  username       VARCHAR(50)  NOT NULL UNIQUE,
  password_hash  VARCHAR(255) NOT NULL,
  created_at     TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

-- 2) Projects belong to one user
CREATE TABLE IF NOT EXISTS projects (
  project_id   INT AUTO_INCREMENT PRIMARY KEY,
  user_id      INT          NOT NULL,
  name         VARCHAR(100) NOT NULL,
  description  TEXT,
  CONSTRAINT fk_project_user FOREIGN KEY (user_id)
    REFERENCES users(user_id) ON DELETE CASCADE
);

-- 3) Tasks belong to one project
CREATE TABLE IF NOT EXISTS tasks (
  task_id     INT AUTO_INCREMENT PRIMARY KEY,
  project_id  INT          NOT NULL,
  title       VARCHAR(100) NOT NULL,
  status      ENUM('OPEN','DONE') NOT NULL DEFAULT 'OPEN',
  CONSTRAINT fk_task_project FOREIGN KEY (project_id)
    REFERENCES projects(project_id) ON DELETE CASCADE
);

-- 4) One row per tracked work session
CREATE TABLE IF NOT EXISTS time_entries (
  entry_id          INT AUTO_INCREMENT PRIMARY KEY,
  task_id           INT      NOT NULL,
  start_time        DATETIME NOT NULL,
  end_time          DATETIME NULL,
  duration_seconds  INT      NOT NULL DEFAULT 0,
  CONSTRAINT fk_entry_task FOREIGN KEY (task_id)
    REFERENCES tasks(task_id) ON DELETE CASCADE,
  INDEX idx_entry_start (start_time)
);
