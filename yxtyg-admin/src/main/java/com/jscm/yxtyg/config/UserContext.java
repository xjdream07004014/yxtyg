package com.jscm.yxtyg.config;

/**
 * 用户上下文（ThreadLocal）
 * <p>
 * 基于请求头 X-User-Name 和 X-User-Role 解析当前用户身份，
 * 在请求线程内全局可用，避免每个方法传参。
 */
public class UserContext {

    private static final ThreadLocal<String> USERNAME = new ThreadLocal<>();
    private static final ThreadLocal<String> ROLE = new ThreadLocal<>();

    public static void set(String username, String role) {
        USERNAME.set(username);
        ROLE.set(role);
    }

    public static void clear() {
        USERNAME.remove();
        ROLE.remove();
    }

    public static String getUsername() {
        String username = USERNAME.get();
        return username != null ? username : "system";
    }

    public static String getRole() {
        return ROLE.get();
    }

    public static boolean isProductManager() {
        return com.jscm.yxtyg.common.constants.UserRole.PRODUCT_MANAGER.equals(getRole());
    }

    public static boolean isDevAdmin() {
        return com.jscm.yxtyg.common.constants.UserRole.DEV_ADMIN.equals(getRole());
    }

    public static boolean isSysAdmin() {
        return com.jscm.yxtyg.common.constants.UserRole.SYS_ADMIN.equals(getRole());
    }

    public static boolean hasRole(String role) {
        return role != null && role.equals(getRole());
    }
}
