package com.jscm.yxtyg.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * 用户上下文拦截器
 * <p>
 * 从请求头中解析 X-User-Name 和 X-User-Role，
 * 存入 ThreadLocal，供后续 Service 层使用。
 */
@Slf4j
@Component
public class UserContextInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String rawUsername = request.getHeader("X-User-Name");
        String rawRole = request.getHeader("X-User-Role");

        if (rawUsername != null && rawRole != null) {
            String username = rawUsername;
            String role = rawRole;
            try {
                username = URLDecoder.decode(rawUsername, StandardCharsets.UTF_8.name());
                role = URLDecoder.decode(rawRole, StandardCharsets.UTF_8.name());
            } catch (Exception e) {
                log.warn("请求头解码失败，使用原始值：username={}, role={}", rawUsername, rawRole);
            }
            UserContext.set(username, role);
            log.debug("用户上下文设置：username={}, role={}", username, role);
        } else {
            UserContext.set("system", "sys_admin");
            log.debug("请求头缺失用户身份，使用默认system/sys_admin");
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
        log.debug("用户上下文已清理");
    }
}
