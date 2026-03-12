package com.student.entity;

public final class JobBehaviorType {

    private JobBehaviorType() {
    }

    public static final String EXPOSURE = "EXPOSURE";
    public static final String CLICK = "CLICK";
    public static final String DELIVER = "DELIVER";

    public static boolean isValid(String type) {
        if (type == null) {
            return false;
        }
        return EXPOSURE.equalsIgnoreCase(type)
                || CLICK.equalsIgnoreCase(type)
                || DELIVER.equalsIgnoreCase(type);
    }
}
