-- 新增学生投递简历记录表
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `ResumeDelivery` (
    `DeliveryID` INT NOT NULL AUTO_INCREMENT,
    `StudentID` INT NOT NULL,
    `UnitID` INT NOT NULL,
    `FileID` INT NOT NULL,
    `Note` VARCHAR(500) NULL,
    `Status` INT NOT NULL DEFAULT 0 COMMENT '0已投递',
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
