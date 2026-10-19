SET NAMES utf8mb4;
UPDATE user SET status = _utf8mb4 0xE6ADA3E5B8B8 WHERE username IN ('admin','testuser');
SELECT username, HEX(status), status, role FROM user;
