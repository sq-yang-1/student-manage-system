-- 新增岗位表（岗位推荐功能）
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `JobPost` (
    `JobID` INT NOT NULL AUTO_INCREMENT,
    `UnitID` INT NOT NULL,
    `Title` VARCHAR(128) NOT NULL,
    `JobType` VARCHAR(64) NULL,
    `City` VARCHAR(64) NULL,
    `Education` VARCHAR(64) NULL,
    `SalaryMin` INT NULL,
    `SalaryMax` INT NULL,
    `Description` VARCHAR(2000) NULL,
    `Status` INT NOT NULL DEFAULT 1 COMMENT '0关闭,1招聘中',
    `ValidFrom` DATETIME NULL COMMENT '岗位生效时间',
    `ValidUntil` DATETIME NULL COMMENT '岗位失效时间',
    `CreatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `UpdatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`JobID`),
    KEY `idx_jobpost_unit` (`UnitID`),
    KEY `idx_jobpost_city` (`City`),
    KEY `idx_jobpost_status` (`Status`),
    KEY `idx_jobpost_valid_until` (`ValidUntil`),
    CONSTRAINT `fk_jobpost_unit`
        FOREIGN KEY (`UnitID`) REFERENCES `Unit` (`UnitID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
