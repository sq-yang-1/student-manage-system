package com.student.entity;

public final class DiscussionTopicStatus {

    private DiscussionTopicStatus() {
    }

    public static final String PENDING = "PENDING";
    public static final String RESOLVED = "RESOLVED";

    public static boolean isValid(String value) {
        return PENDING.equalsIgnoreCase(value) || RESOLVED.equalsIgnoreCase(value);
    }
}
