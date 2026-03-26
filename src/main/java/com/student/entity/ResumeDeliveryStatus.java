package com.student.entity;

public final class ResumeDeliveryStatus {

    private ResumeDeliveryStatus() {
    }

    public static final int DELIVERING = 0;
    public static final int VIEWED = 1;
    public static final int INTERVIEWING = 2;
    public static final int HIRED = 3;
    public static final int REJECTED = 4;
    public static final int WITHDRAWN = 5;

    public static boolean isValid(Integer status) {
        return status != null
                && (status == DELIVERING
                || status == VIEWED
                || status == INTERVIEWING
                || status == HIRED
                || status == REJECTED
                || status == WITHDRAWN);
    }

    public static String labelOf(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case DELIVERING -> "投递中";
            case VIEWED -> "已查看";
            case INTERVIEWING -> "面试中";
            case HIRED -> "已录用";
            case REJECTED -> "已淘汰";
            case WITHDRAWN -> "已撤回";
            default -> "未知";
        };
    }

    public static boolean isLocked(Integer status) {
        return status != null && (status == INTERVIEWING || status == HIRED);
    }
}
