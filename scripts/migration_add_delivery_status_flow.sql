-- 为简历投递增加状态流转与状态历史表
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

ALTER TABLE `ResumeDelivery`
    MODIFY COLUMN `Status` INT NOT NULL DEFAULT 0 COMMENT '0投递中,1已查看,2面试中,3已录用,4已淘汰,5已撤回';

CREATE TABLE IF NOT EXISTS `ResumeDeliveryStatusHistory` (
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

INSERT INTO `ResumeDeliveryStatusHistory` (`DeliveryID`, `FromStatus`, `ToStatus`, `OperatorPersonID`, `OperatorStyle`, `Remark`, `CreatedAt`)
SELECT rd.`DeliveryID`, NULL, rd.`Status`, rd.`StudentID`, 1, '历史初始化', COALESCE(rd.`CreatedAt`, NOW())
FROM `ResumeDelivery` rd
LEFT JOIN `ResumeDeliveryStatusHistory` h ON h.`DeliveryID` = rd.`DeliveryID`
WHERE h.`DeliveryID` IS NULL;

SET FOREIGN_KEY_CHECKS = 1;
