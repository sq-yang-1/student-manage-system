package com.student.security;

public final class AclPermission {

    private AclPermission() {
    }

    public static final int CREATE = 1;
    public static final int DELETE = 2;
    public static final int UPDATE = 4;
    public static final int READ = 8;
    public static final int ALL = CREATE | DELETE | UPDATE | READ;

    public static boolean has(int state, int permission) {
        return (state & permission) == permission;
    }
}
