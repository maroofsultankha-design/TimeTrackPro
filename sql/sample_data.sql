-- Optional demo data (run after schema.sql):  mysql -u root -p timetracker < sql/sample_data.sql
-- Demo users sign in with password  user123
USE timetracker;

INSERT IGNORE INTO users (name, email, password_hash, role) VALUES
  ('Asha Verma',  'asha@timetrack.com',  '6OLkVKErWDFcovob8B9IDA==:yI+aavpn7btQbe4Ty7IKsbpcieExyvaM66E/dZTaRoA=', 'USER'),
  ('Rohan Mehta', 'rohan@timetrack.com', '6OLkVKErWDFcovob8B9IDA==:yI+aavpn7btQbe4Ty7IKsbpcieExyvaM66E/dZTaRoA=', 'USER');

-- A few logs for the last days (relative to today)
INSERT INTO time_logs (user_id, log_date, start_time, end_time, hours, task_description)
SELECT u.user_id, CURDATE() - INTERVAL d.n DAY, '09:00', '12:30', 3.50, 'Database design'
FROM users u JOIN (SELECT 1 n UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5) d
WHERE u.email IN ('asha@timetrack.com', 'rohan@timetrack.com');

INSERT INTO time_logs (user_id, log_date, start_time, end_time, hours, task_description)
SELECT u.user_id, CURDATE() - INTERVAL d.n DAY, '14:00', '17:00', 3.00, 'UI development'
FROM users u JOIN (SELECT 1 n UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5) d
WHERE u.email IN ('asha@timetrack.com', 'rohan@timetrack.com');
