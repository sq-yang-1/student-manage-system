-- 基础初始化数据（依赖 init_schema_from_entities.sql）
-- 默认管理员：
--   用户名: admin
--   密码: Admin@123456

START TRANSACTION;

INSERT INTO `Person` (`Name`, `Password`, `Mail`, `Style`)
VALUES ('admin', '$2a$10$lE4TIcSAI/hQp./POxxMQ.keMc9caLaXvUTZhPjmrCpKIdZQQ2OPe', 'admin@example.com', 2);

COMMIT;

