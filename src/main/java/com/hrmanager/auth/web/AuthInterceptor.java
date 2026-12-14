package com.hrmanager.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmanager.auth.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final ObjectMapper objectMapper;
    private final SessionPolicy sessionPolicy;
    private final AuthService authService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        HttpSession session = request.getSession(false);
        Long userId = session == null ? null : (Long) session.getAttribute(SessionKeys.USER_ID);
        if (userId == null) {
            write(response, HttpServletResponse.SC_UNAUTHORIZED, "未登录");
            return false;
        }
        if (exceedsAbsoluteTimeout(session)) {
            session.invalidate();
            write(response, HttpServletResponse.SC_UNAUTHORIZED, "登录已过期，请重新登录");
            return false;
        }
        LoginUser user = authService.resume(userId, (Integer) session.getAttribute(SessionKeys.SESSION_VERSION));
        if (user == null) {
            session.invalidate();
            write(response, HttpServletResponse.SC_UNAUTHORIZED, "登录已失效，请重新登录");
            return false;
        }
        // 先记下登录用户, 请求被拒绝时日志也能看到是谁
        request.setAttribute(SessionKeys.LOGIN_USER, user);
        String path = request.getRequestURI();
        if (user.isMustChangePassword()
                && !path.equals("/api/auth/change-password")
                && !path.equals("/api/auth/me")
                && !path.equals("/api/auth/logout")) {
            write(response, HttpServletResponse.SC_FORBIDDEN, "请先修改初始密码");
            return false;
        }
        if (path.startsWith("/api/admin/")) {
            String required = requiredPermission(path);
            if (required == null || !user.getPermissions().contains(required)) {
                write(response, HttpServletResponse.SC_FORBIDDEN, "无权限操作");
                return false;
            }
        }
        return true;
    }

    private boolean exceedsAbsoluteTimeout(HttpSession session) {
        Object loginAt = session.getAttribute(SessionKeys.LOGIN_AT);
        if (!(loginAt instanceof Long)) {
            return false;
        }
        long elapsed = System.currentTimeMillis() - (Long) loginAt;
        return elapsed >= sessionPolicy.getAbsoluteTimeout().toMillis();
    }

    private String requiredPermission(String path) {
        if (path.startsWith("/api/admin/attendance")) {
            return "admin-attendance";
        }
        if (path.startsWith("/api/admin/notices")) {
            return "admin-notice";
        }
        if (path.startsWith("/api/admin/templates")) {
            return "admin-template";
        }
        if (path.startsWith("/api/admin/departments")) {
            return "admin-dept";
        }
        if (path.startsWith("/api/admin/wecom")) {
            return "admin-notice";
        }
        if (path.startsWith("/api/admin/roles") || path.equals("/api/admin/menus")) {
            return "admin-role";
        }
        if (path.startsWith("/api/admin/users")) {
            return "admin-user";
        }
        if (path.startsWith("/api/admin/transfers")) {
            return "admin-transfer";
        }
        return null;
    }

    private void write(HttpServletResponse response, int status, String message) throws Exception {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.error(message)));
    }
}
