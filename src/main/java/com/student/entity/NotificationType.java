package com.student.entity;

public final class NotificationType {

    private NotificationType() {
    }

    public static final String DELIVERY_STATUS_CHANGED = "DELIVERY_STATUS_CHANGED";
    public static final String NEW_INTERVIEW = "NEW_INTERVIEW";
    public static final String INTERVIEW_ACKNOWLEDGED = "INTERVIEW_ACKNOWLEDGED";
    public static final String DISCUSSION_REPLY = "DISCUSSION_REPLY";
    public static final String DISCUSSION_PENDING = "DISCUSSION_PENDING";
    public static final String INTERNSHIP_SCORE_PUBLISHED = "INTERNSHIP_SCORE_PUBLISHED";
}
