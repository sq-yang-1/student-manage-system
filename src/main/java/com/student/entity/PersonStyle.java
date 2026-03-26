package com.student.entity;

import java.util.LinkedHashSet;
import java.util.Set;

public final class PersonStyle {

    private PersonStyle() {
    }

    public static final int STUDENT = 1;
    public static final int ADMIN = 2;
    public static final int COMPANY = 3;
    public static final int TEACHER = 4;

    public static boolean isValid(Integer style) {
        return style != null
                && (style == STUDENT
                || style == ADMIN
                || style == COMPANY
                || style == TEACHER);
    }

    public static String labelOf(Integer style) {
        if (style == null) {
            return "未知角色";
        }
        return switch (style) {
            case STUDENT -> "学生";
            case ADMIN -> "管理员";
            case COMPANY -> "企业";
            case TEACHER -> "教师";
            default -> "未知角色";
        };
    }

    public static String authorityOf(Integer style) {
        if (style == null) {
            return "ROLE_USER";
        }
        return switch (style) {
            case ADMIN -> "ROLE_ADMIN";
            case COMPANY -> "ROLE_COMPANY";
            case TEACHER -> "ROLE_TEACHER";
            case STUDENT -> "ROLE_STUDENT";
            default -> "ROLE_USER";
        };
    }

    public static Set<Integer> normalizeRoles(Iterable<Integer> roles, Integer fallbackStyle) {
        LinkedHashSet<Integer> normalized = new LinkedHashSet<>();
        if (roles != null) {
            for (Integer role : roles) {
                if (isValid(role)) {
                    normalized.add(role);
                }
            }
        }
        if (normalized.isEmpty() && isValid(fallbackStyle)) {
            normalized.add(fallbackStyle);
        }
        if (normalized.isEmpty()) {
            normalized.add(STUDENT);
        }
        return normalized;
    }
}
