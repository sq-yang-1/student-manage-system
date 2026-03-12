package com.student.entity;

public final class InterviewStatus {

    private InterviewStatus() {
    }

    public static final int SCHEDULED = 0;
    public static final int ACKNOWLEDGED = 1;

    public static boolean isValid(Integer status) {
        return status != null && (status == SCHEDULED || status == ACKNOWLEDGED);
    }

    public static String labelOf(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case SCHEDULED -> "待确认";
            case ACKNOWLEDGED -> "已确认";
            default -> "未知";
        };
    }
}
