SET NAMES utf8mb4;
INSERT INTO system_config (config_key, config_value, config_name, config_type)
VALUES ('site_logo', '/uploads/2026/10/19/e7d8d013ff7a4e1fbfe22fcf4480f4ac.png', '网站Logo', 'image')
ON DUPLICATE KEY UPDATE config_value=VALUES(config_value);
INSERT INTO system_config (config_key, config_value, config_name, config_type)
VALUES ('site_favicon', '/uploads/2026/10/19/bd9012cf2b5d4ae3be3e7e64b624b670.png', '网站图标', 'image')
ON DUPLICATE KEY UPDATE config_value=VALUES(config_value);
SELECT config_key, config_value FROM system_config WHERE config_key IN ('site_logo','site_favicon');
