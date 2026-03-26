SET NAMES utf8mb4;

ALTER TABLE `JobPost`
    ADD COLUMN IF NOT EXISTS `ValidFrom` DATETIME NULL COMMENT '岗位生效时间' AFTER `Status`,
    ADD COLUMN IF NOT EXISTS `ValidUntil` DATETIME NULL COMMENT '岗位失效时间' AFTER `ValidFrom`;

CREATE INDEX `idx_jobpost_valid_until` ON `JobPost` (`ValidUntil`);
