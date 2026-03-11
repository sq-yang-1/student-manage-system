-- Unit 显式归属迁移：由邮箱近似关联迁移到 Unit.OwnerPersonID 精确关联
-- 建议在 MySQL 8.0+ 执行，并先做库备份。

START TRANSACTION;

-- 1) 增加归属字段
ALTER TABLE `Unit`
    ADD COLUMN `OwnerPersonID` INT NULL COMMENT '单位归属账号(Person.PersonID)' AFTER `Email`;

-- 2) 按历史逻辑回填
--    优先使用新角色语义（企业账号：Style=3，且 Person.Mail = Unit.Email）
UPDATE `Unit` u
JOIN `Person` p
  ON p.`Mail` = u.`Email`
 AND p.`Style` = 3
SET u.`OwnerPersonID` = p.`PersonID`
WHERE u.`OwnerPersonID` IS NULL;

--    兼容旧版本（企业曾写入 Style=1）：且没有 StuInfo 的账号才视为企业候选
UPDATE `Unit` u
JOIN `Person` p
  ON p.`Mail` = u.`Email`
 AND p.`Style` = 1
LEFT JOIN `StuInfo` s
  ON s.`PersonID` = p.`PersonID`
SET u.`OwnerPersonID` = p.`PersonID`
WHERE u.`OwnerPersonID` IS NULL
  AND s.`PersonID` IS NULL;

-- 3) 约束与索引：一个企业账号只允许绑定一个单位
ALTER TABLE `Unit`
    ADD UNIQUE KEY `uk_unit_owner_person` (`OwnerPersonID`);

ALTER TABLE `Unit`
    ADD CONSTRAINT `fk_unit_owner_person`
        FOREIGN KEY (`OwnerPersonID`) REFERENCES `Person` (`PersonID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT;

COMMIT;
