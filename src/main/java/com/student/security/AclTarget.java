package com.student.security;

import java.util.List;
import java.util.Map;

public final class AclTarget {

    private AclTarget() {
    }

    public static final String USER_ADMIN = "USER_ADMIN";
    public static final String STUDENT_ARCHIVE = "STUDENT_ARCHIVE";
    public static final String DISCUSSION = "DISCUSSION";
    public static final String RESUME = "RESUME";
    public static final String DELIVERY = "DELIVERY";
    public static final String RECOMMENDATION = "RECOMMENDATION";
    public static final String INTERNSHIP_SCORE = "INTERNSHIP_SCORE";
    public static final String INTERNSHIP_LOG = "INTERNSHIP_LOG";

    private static final List<String> ORDERED_TARGETS = List.of(
            USER_ADMIN,
            STUDENT_ARCHIVE,
            DISCUSSION,
            RESUME,
            DELIVERY,
            RECOMMENDATION,
            INTERNSHIP_SCORE,
            INTERNSHIP_LOG
    );

    private static final Map<String, String> LABELS = Map.of(
            USER_ADMIN, "用户管理",
            STUDENT_ARCHIVE, "学生档案",
            DISCUSSION, "讨论区",
            RESUME, "简历管理",
            DELIVERY, "投递管理",
            RECOMMENDATION, "岗位推荐",
            INTERNSHIP_SCORE, "实习评分",
            INTERNSHIP_LOG, "实习日志"
    );

    public static List<String> orderedTargets() {
        return ORDERED_TARGETS;
    }

    public static boolean isSupported(String targetCode) {
        return ORDERED_TARGETS.contains(targetCode);
    }

    public static String labelOf(String targetCode) {
        return LABELS.getOrDefault(targetCode, targetCode);
    }
}
