SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS `JobBehavior` (
    `BehaviorID` INT NOT NULL AUTO_INCREMENT,
    `StudentID` INT NOT NULL,
    `JobID` INT NULL,
    `UnitID` INT NULL,
    `BehaviorType` VARCHAR(32) NOT NULL COMMENT 'EXPOSURE/CLICK/DELIVER',
    `Source` VARCHAR(64) NULL COMMENT '如 RECOMMEND',
    `SourceRank` INT NULL,
    `CreatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`BehaviorID`),
    KEY `idx_job_behavior_student_time` (`StudentID`, `CreatedAt`),
    KEY `idx_job_behavior_job_type` (`JobID`, `BehaviorType`),
    KEY `idx_job_behavior_unit_type` (`UnitID`, `BehaviorType`),
    CONSTRAINT `fk_job_behavior_student`
        FOREIGN KEY (`StudentID`) REFERENCES `Person` (`PersonID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT,
    CONSTRAINT `fk_job_behavior_job`
        FOREIGN KEY (`JobID`) REFERENCES `JobPost` (`JobID`)
        ON DELETE SET NULL
        ON UPDATE RESTRICT,
    CONSTRAINT `fk_job_behavior_unit`
        FOREIGN KEY (`UnitID`) REFERENCES `Unit` (`UnitID`)
        ON DELETE SET NULL
        ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;
