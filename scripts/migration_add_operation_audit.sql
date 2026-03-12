SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS `OperationAudit` (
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

SET FOREIGN_KEY_CHECKS = 1;
