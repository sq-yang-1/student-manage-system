-- 根据当前实体类生成的初始化建表脚本（MySQL 8.0+）
-- 来源：Person, StuInfo, Unit, JobPost, Files, ResumeDelivery, StudentUnitMessage, GetJobInfo, Student

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `StudentUnitMessage`;
DROP TABLE IF EXISTS `OperationAudit`;
DROP TABLE IF EXISTS `JobBehavior`;
DROP TABLE IF EXISTS `Notification`;
DROP TABLE IF EXISTS `Interview`;
DROP TABLE IF EXISTS `ResumeDeliveryStatusHistory`;
DROP TABLE IF EXISTS `ResumeDelivery`;
DROP TABLE IF EXISTS `JobPost`;
DROP TABLE IF EXISTS `Files`;
DROP TABLE IF EXISTS `GetJobInfo`;
DROP TABLE IF EXISTS `StuInfo`;
DROP TABLE IF EXISTS `Unit`;
DROP TABLE IF EXISTS `student`;
DROP TABLE IF EXISTS `Person`;

CREATE TABLE `Person` (
    `PersonID` INT NOT NULL AUTO_INCREMENT,
    `Name` VARCHAR(64) NOT NULL,
    `Password` VARCHAR(255) NOT NULL,
    `Mail` VARCHAR(128) NULL,
    `Style` INT NOT NULL DEFAULT 1 COMMENT '1学生, 2管理员, 3企业',
    PRIMARY KEY (`PersonID`),
    UNIQUE KEY `uk_person_name` (`Name`),
    KEY `idx_person_style` (`Style`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `StuInfo` (
    `PersonID` INT NOT NULL COMMENT '与 Person.PersonID 对应',
    `Name` VARCHAR(64) NULL,
    `Sex` VARCHAR(16) NULL,
    `No` VARCHAR(64) NULL COMMENT '学号',
    `Class` VARCHAR(64) NULL,
    `Grade` VARCHAR(32) NULL,
    `Col` VARCHAR(64) NULL COMMENT '学院',
    `Teacher` VARCHAR(64) NULL,
    PRIMARY KEY (`PersonID`),
    CONSTRAINT `fk_stuinfo_person`
        FOREIGN KEY (`PersonID`) REFERENCES `Person` (`PersonID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `Unit` (
    `UnitID` INT NOT NULL AUTO_INCREMENT,
    `UnitName` VARCHAR(128) NOT NULL,
    `UnitType` VARCHAR(64) NULL,
    `ContactPerson` VARCHAR(64) NULL,
    `Phone` VARCHAR(32) NULL,
    `Email` VARCHAR(128) NULL,
    `OwnerPersonID` INT NULL COMMENT '单位归属账号(Person.PersonID)',
    `Address` VARCHAR(255) NULL,
    `City` VARCHAR(64) NULL,
    `Province` VARCHAR(64) NULL,
    `Website` VARCHAR(255) NULL,
    `Description` TEXT NULL,
    `Status` INT NOT NULL DEFAULT 1,
    `CreatedAt` DATETIME NULL DEFAULT CURRENT_TIMESTAMP,
    `UpdatedAt` DATETIME NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`UnitID`),
    UNIQUE KEY `uk_unit_name` (`UnitName`),
    UNIQUE KEY `uk_unit_owner_person` (`OwnerPersonID`),
    KEY `idx_unit_city` (`City`),
    CONSTRAINT `fk_unit_owner_person`
        FOREIGN KEY (`OwnerPersonID`) REFERENCES `Person` (`PersonID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `JobPost` (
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
    `CreatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `UpdatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`JobID`),
    KEY `idx_jobpost_unit` (`UnitID`),
    KEY `idx_jobpost_city` (`City`),
    KEY `idx_jobpost_status` (`Status`),
    CONSTRAINT `fk_jobpost_unit`
        FOREIGN KEY (`UnitID`) REFERENCES `Unit` (`UnitID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `Files` (
    `FileID` INT NOT NULL AUTO_INCREMENT,
    `FileName` VARCHAR(255) NOT NULL,
    `FileUrl` VARCHAR(512) NOT NULL,
    `FileKind` VARCHAR(128) NULL,
    `PersonID` INT NULL,
    PRIMARY KEY (`FileID`),
    KEY `idx_files_person` (`PersonID`),
    CONSTRAINT `fk_files_person`
        FOREIGN KEY (`PersonID`) REFERENCES `Person` (`PersonID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `ResumeDelivery` (
    `DeliveryID` INT NOT NULL AUTO_INCREMENT,
    `StudentID` INT NOT NULL,
    `UnitID` INT NOT NULL,
    `FileID` INT NOT NULL,
    `Note` VARCHAR(500) NULL,
    `Status` INT NOT NULL DEFAULT 0 COMMENT '0投递中,1已查看,2面试中,3已录用,4已淘汰',
    `CreatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `UpdatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`DeliveryID`),
    UNIQUE KEY `uk_delivery_student_unit_file` (`StudentID`, `UnitID`, `FileID`),
    KEY `idx_delivery_unit` (`UnitID`),
    KEY `idx_delivery_file` (`FileID`),
    KEY `idx_delivery_created` (`CreatedAt`),
    CONSTRAINT `fk_delivery_student`
        FOREIGN KEY (`StudentID`) REFERENCES `Person` (`PersonID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT,
    CONSTRAINT `fk_delivery_unit`
        FOREIGN KEY (`UnitID`) REFERENCES `Unit` (`UnitID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT,
    CONSTRAINT `fk_delivery_file`
        FOREIGN KEY (`FileID`) REFERENCES `Files` (`FileID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `ResumeDeliveryStatusHistory` (
    `HistoryID` INT NOT NULL AUTO_INCREMENT,
    `DeliveryID` INT NOT NULL,
    `FromStatus` INT NULL,
    `ToStatus` INT NOT NULL,
    `OperatorPersonID` INT NOT NULL,
    `OperatorStyle` INT NULL,
    `Remark` VARCHAR(500) NULL,
    `CreatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`HistoryID`),
    KEY `idx_history_delivery` (`DeliveryID`),
    KEY `idx_history_created` (`CreatedAt`),
    CONSTRAINT `fk_history_delivery`
        FOREIGN KEY (`DeliveryID`) REFERENCES `ResumeDelivery` (`DeliveryID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT,
    CONSTRAINT `fk_history_operator`
        FOREIGN KEY (`OperatorPersonID`) REFERENCES `Person` (`PersonID`)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `Interview` (
    `InterviewID` INT NOT NULL AUTO_INCREMENT,
    `DeliveryID` INT NOT NULL,
    `UnitID` INT NOT NULL,
    `StudentID` INT NOT NULL,
    `InterviewTime` DATETIME NOT NULL,
    `Location` VARCHAR(255) NOT NULL,
    `Note` VARCHAR(500) NULL,
    `Status` INT NOT NULL DEFAULT 0 COMMENT '0待确认,1已确认',
    `StudentAckAt` DATETIME NULL,
    `CreatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `UpdatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`InterviewID`),
    KEY `idx_interview_delivery` (`DeliveryID`),
    KEY `idx_interview_unit` (`UnitID`),
    KEY `idx_interview_student` (`StudentID`),
    KEY `idx_interview_time` (`InterviewTime`),
    CONSTRAINT `fk_interview_delivery`
        FOREIGN KEY (`DeliveryID`) REFERENCES `ResumeDelivery` (`DeliveryID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT,
    CONSTRAINT `fk_interview_unit`
        FOREIGN KEY (`UnitID`) REFERENCES `Unit` (`UnitID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT,
    CONSTRAINT `fk_interview_student`
        FOREIGN KEY (`StudentID`) REFERENCES `Person` (`PersonID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `Notification` (
    `NotificationID` INT NOT NULL AUTO_INCREMENT,
    `PersonID` INT NOT NULL,
    `Type` VARCHAR(64) NOT NULL,
    `Title` VARCHAR(128) NOT NULL,
    `Content` VARCHAR(1000) NULL,
    `IsRead` INT NOT NULL DEFAULT 0,
    `RefType` VARCHAR(64) NULL,
    `RefID` INT NULL,
    `CreatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `ReadAt` DATETIME NULL,
    PRIMARY KEY (`NotificationID`),
    KEY `idx_notification_person_read` (`PersonID`, `IsRead`),
    KEY `idx_notification_created` (`CreatedAt`),
    CONSTRAINT `fk_notification_person`
        FOREIGN KEY (`PersonID`) REFERENCES `Person` (`PersonID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `JobBehavior` (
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

CREATE TABLE `OperationAudit` (
    `AuditID` INT NOT NULL AUTO_INCREMENT,
    `OperatorPersonID` INT NOT NULL,
    `OperatorStyle` INT NULL,
    `Action` VARCHAR(64) NOT NULL,
    `TargetType` VARCHAR(64) NOT NULL,
    `TargetID` INT NULL,
    `Detail` VARCHAR(1000) NULL,
    `RequestURI` VARCHAR(255) NULL,
    `ClientIP` VARCHAR(64) NULL,
    `TraceID` VARCHAR(64) NULL,
    `CreatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`AuditID`),
    KEY `idx_audit_operator` (`OperatorPersonID`),
    KEY `idx_audit_action_time` (`Action`, `CreatedAt`),
    CONSTRAINT `fk_audit_operator`
        FOREIGN KEY (`OperatorPersonID`) REFERENCES `Person` (`PersonID`)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `StudentUnitMessage` (
    `MessageID` INT NOT NULL AUTO_INCREMENT,
    `StudentID` INT NOT NULL COMMENT '发送者/会话所属学生 PersonID',
    `UnitID` INT NOT NULL,
    `FromRole` INT NOT NULL COMMENT '1学生发送, 2企业发送',
    `Content` VARCHAR(2000) NOT NULL,
    `IsRead` INT NOT NULL DEFAULT 0,
    `CreatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `UpdatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`MessageID`),
    KEY `idx_msg_student` (`StudentID`),
    KEY `idx_msg_unit` (`UnitID`),
    KEY `idx_msg_created` (`CreatedAt`),
    CONSTRAINT `fk_msg_student`
        FOREIGN KEY (`StudentID`) REFERENCES `Person` (`PersonID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT,
    CONSTRAINT `fk_msg_unit`
        FOREIGN KEY (`UnitID`) REFERENCES `Unit` (`UnitID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `GetJobInfo` (
    `GetJobInfoID` INT NOT NULL AUTO_INCREMENT,
    `PersonID` INT NULL,
    `Name` VARCHAR(64) NULL,
    `Sex` VARCHAR(16) NULL,
    `Email` VARCHAR(128) NULL,
    `Phone` VARCHAR(32) NULL,
    `Address` VARCHAR(255) NULL,
    `AddrNum` VARCHAR(64) NULL,
    `Education` VARCHAR(64) NULL,
    `Strong` VARCHAR(255) NULL,
    `Experience` TEXT NULL,
    `Introduction` TEXT NULL,
    `Type` VARCHAR(64) NULL,
    `WorkPosition` VARCHAR(128) NULL,
    `WorkCity` VARCHAR(64) NULL,
    `Wage` VARCHAR(64) NULL,
    `Other` TEXT NULL,
    PRIMARY KEY (`GetJobInfoID`),
    KEY `idx_getjobinfo_person` (`PersonID`),
    CONSTRAINT `fk_getjobinfo_person`
        FOREIGN KEY (`PersonID`) REFERENCES `Person` (`PersonID`)
        ON DELETE SET NULL
        ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 对应 Student 实体（用于测试接口）
CREATE TABLE `student` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(64) NULL,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;
