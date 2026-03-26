ALTER TABLE `Person`
    MODIFY COLUMN `Style` INT NOT NULL DEFAULT 1 COMMENT '1学生,2管理员,3企业,4教师';

ALTER TABLE `ResumeDelivery`
    MODIFY COLUMN `Status` INT NOT NULL DEFAULT 0 COMMENT '0投递中,1已查看,2面试中,3已录用,4已淘汰,5已撤回';

ALTER TABLE `Notification`
    MODIFY COLUMN `Type` VARCHAR(64) NOT NULL;

CREATE TABLE IF NOT EXISTS `PersonRoleAssignment` (
    `AssignmentID` INT NOT NULL AUTO_INCREMENT,
    `PersonID` INT NOT NULL,
    `RoleCode` INT NOT NULL,
    `Priority` INT NOT NULL DEFAULT 1,
    `IsPrimaryRole` INT NOT NULL DEFAULT 0,
    `CreatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `UpdatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`AssignmentID`),
    UNIQUE KEY `uk_role_assignment_person_role` (`PersonID`, `RoleCode`),
    KEY `idx_role_assignment_priority` (`PersonID`, `Priority`),
    CONSTRAINT `fk_role_assignment_person`
        FOREIGN KEY (`PersonID`) REFERENCES `Person` (`PersonID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT
);

CREATE TABLE IF NOT EXISTS `AccessControlEntry` (
    `EntryID` INT NOT NULL AUTO_INCREMENT,
    `PersonID` INT NOT NULL,
    `TargetCode` VARCHAR(64) NOT NULL,
    `AclState` INT NOT NULL DEFAULT 0,
    `AclAdminUserState` INT NOT NULL DEFAULT 1,
    `CreatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `UpdatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`EntryID`),
    UNIQUE KEY `uk_acl_person_target` (`PersonID`, `TargetCode`),
    CONSTRAINT `fk_acl_person`
        FOREIGN KEY (`PersonID`) REFERENCES `Person` (`PersonID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT
);

CREATE TABLE IF NOT EXISTS `DiscussionTopic` (
    `TopicID` INT NOT NULL AUTO_INCREMENT,
    `AuthorPersonID` INT NOT NULL,
    `AuthorStyle` INT NULL,
    `Title` VARCHAR(128) NOT NULL,
    `Content` VARCHAR(2000) NOT NULL,
    `Status` VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    `CreatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `UpdatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `ResolvedAt` DATETIME NULL,
    PRIMARY KEY (`TopicID`),
    KEY `idx_discussion_topic_author` (`AuthorPersonID`),
    KEY `idx_discussion_topic_status_time` (`Status`, `UpdatedAt`),
    CONSTRAINT `fk_discussion_topic_author`
        FOREIGN KEY (`AuthorPersonID`) REFERENCES `Person` (`PersonID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT
);

CREATE TABLE IF NOT EXISTS `DiscussionReply` (
    `ReplyID` INT NOT NULL AUTO_INCREMENT,
    `TopicID` INT NOT NULL,
    `AuthorPersonID` INT NOT NULL,
    `AuthorStyle` INT NULL,
    `Content` VARCHAR(2000) NOT NULL,
    `CreatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `UpdatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`ReplyID`),
    KEY `idx_discussion_reply_topic_time` (`TopicID`, `CreatedAt`),
    KEY `idx_discussion_reply_author` (`AuthorPersonID`),
    CONSTRAINT `fk_discussion_reply_topic`
        FOREIGN KEY (`TopicID`) REFERENCES `DiscussionTopic` (`TopicID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT,
    CONSTRAINT `fk_discussion_reply_author`
        FOREIGN KEY (`AuthorPersonID`) REFERENCES `Person` (`PersonID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT
);

CREATE TABLE IF NOT EXISTS `DiscussionAttachment` (
    `AttachmentID` INT NOT NULL AUTO_INCREMENT,
    `TopicID` INT NULL,
    `ReplyID` INT NULL,
    `UploaderPersonID` INT NOT NULL,
    `FileName` VARCHAR(255) NOT NULL,
    `FileUrl` VARCHAR(512) NOT NULL,
    `FileKind` VARCHAR(255) NULL,
    `CreatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`AttachmentID`),
    KEY `idx_discussion_attachment_topic` (`TopicID`),
    KEY `idx_discussion_attachment_reply` (`ReplyID`),
    KEY `idx_discussion_attachment_uploader` (`UploaderPersonID`),
    CONSTRAINT `fk_discussion_attachment_topic`
        FOREIGN KEY (`TopicID`) REFERENCES `DiscussionTopic` (`TopicID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT,
    CONSTRAINT `fk_discussion_attachment_reply`
        FOREIGN KEY (`ReplyID`) REFERENCES `DiscussionReply` (`ReplyID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT,
    CONSTRAINT `fk_discussion_attachment_uploader`
        FOREIGN KEY (`UploaderPersonID`) REFERENCES `Person` (`PersonID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT
);

CREATE TABLE IF NOT EXISTS `InternshipLog` (
    `LogID` INT NOT NULL AUTO_INCREMENT,
    `StudentID` INT NOT NULL,
    `UnitID` INT NOT NULL,
    `LogDate` DATE NOT NULL,
    `Title` VARCHAR(128) NOT NULL,
    `Content` VARCHAR(4000) NOT NULL,
    `WorkHours` INT NULL,
    `CreatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `UpdatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`LogID`),
    KEY `idx_internship_log_student_date` (`StudentID`, `LogDate`),
    KEY `idx_internship_log_unit_date` (`UnitID`, `LogDate`),
    CONSTRAINT `fk_internship_log_student`
        FOREIGN KEY (`StudentID`) REFERENCES `Person` (`PersonID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT,
    CONSTRAINT `fk_internship_log_unit`
        FOREIGN KEY (`UnitID`) REFERENCES `Unit` (`UnitID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT
);

CREATE TABLE IF NOT EXISTS `RecommendationSnapshot` (
    `SnapshotID` INT NOT NULL AUTO_INCREMENT,
    `StudentID` INT NOT NULL,
    `JobID` INT NOT NULL,
    `ContentScore` DOUBLE NULL,
    `CollaborativeScore` DOUBLE NULL,
    `OfflineScore` DOUBLE NULL,
    `OnlineScore` DOUBLE NULL,
    `FinalScore` DOUBLE NULL,
    `ReasonSummary` VARCHAR(1000) NULL,
    `UpdatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`SnapshotID`),
    UNIQUE KEY `uk_recommendation_student_job` (`StudentID`, `JobID`),
    KEY `idx_recommendation_job_score` (`JobID`, `FinalScore`),
    CONSTRAINT `fk_recommendation_student`
        FOREIGN KEY (`StudentID`) REFERENCES `Person` (`PersonID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT,
    CONSTRAINT `fk_recommendation_job`
        FOREIGN KEY (`JobID`) REFERENCES `JobPost` (`JobID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT
);

CREATE TABLE IF NOT EXISTS `InternshipScore` (
    `ScoreID` INT NOT NULL AUTO_INCREMENT,
    `StudentID` INT NOT NULL,
    `UnitID` INT NOT NULL,
    `AttendanceScore` INT NOT NULL,
    `SkillScore` INT NOT NULL,
    `AttitudeScore` INT NOT NULL,
    `ReportScore` INT NOT NULL,
    `FinalScore` DECIMAL(5,2) NOT NULL,
    `Comment` VARCHAR(1000) NULL,
    `EvaluatorPersonID` INT NOT NULL,
    `EvaluatorStyle` INT NULL,
    `CreatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `UpdatedAt` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`ScoreID`),
    UNIQUE KEY `uk_internship_score_student_unit` (`StudentID`, `UnitID`),
    KEY `idx_internship_score_unit` (`UnitID`),
    KEY `idx_internship_score_final` (`FinalScore`),
    CONSTRAINT `fk_internship_score_student`
        FOREIGN KEY (`StudentID`) REFERENCES `Person` (`PersonID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT,
    CONSTRAINT `fk_internship_score_unit`
        FOREIGN KEY (`UnitID`) REFERENCES `Unit` (`UnitID`)
        ON DELETE CASCADE
        ON UPDATE RESTRICT,
    CONSTRAINT `fk_internship_score_evaluator`
        FOREIGN KEY (`EvaluatorPersonID`) REFERENCES `Person` (`PersonID`)
        ON DELETE RESTRICT
        ON UPDATE RESTRICT
);
