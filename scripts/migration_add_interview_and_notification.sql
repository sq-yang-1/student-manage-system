SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS `Interview` (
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

CREATE TABLE IF NOT EXISTS `Notification` (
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

SET FOREIGN_KEY_CHECKS = 1;
