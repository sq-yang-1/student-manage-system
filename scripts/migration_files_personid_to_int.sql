-- Files.PersonID 类型迁移：VARCHAR -> INT
-- 执行前建议备份数据库。

START TRANSACTION;

-- 1) 清理无法转换为数字的历史数据
UPDATE `Files`
SET `PersonID` = NULL
WHERE `PersonID` IS NOT NULL
  AND `PersonID` NOT REGEXP '^[0-9]+$';

-- 2) 转为 INT
ALTER TABLE `Files`
    MODIFY COLUMN `PersonID` INT NULL;

-- 3) 建立索引与外键约束
ALTER TABLE `Files`
    ADD INDEX `idx_files_person` (`PersonID`);

ALTER TABLE `Files`
    ADD CONSTRAINT `fk_files_person`
        FOREIGN KEY (`PersonID`) REFERENCES `Person` (`PersonID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT;

COMMIT;

