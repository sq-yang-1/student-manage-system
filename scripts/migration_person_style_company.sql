-- 历史数据迁移：企业账号角色从 style=1 修正为 style=3
-- 执行前建议先完成 Unit.OwnerPersonID 迁移脚本。

START TRANSACTION;

-- 1) 优先按 OwnerPersonID 修正（精准）
UPDATE `Person` p
JOIN `Unit` u
  ON u.`OwnerPersonID` = p.`PersonID`
SET p.`Style` = 3
WHERE p.`Style` <> 2;

-- 2) 兼容未迁移 OwnerPersonID 的旧数据（邮箱匹配 + 无 StuInfo）
UPDATE `Person` p
JOIN `Unit` u
  ON u.`Email` = p.`Mail`
LEFT JOIN `StuInfo` s
  ON s.`PersonID` = p.`PersonID`
SET p.`Style` = 3
WHERE p.`Style` = 1
  AND s.`PersonID` IS NULL;

COMMIT;

