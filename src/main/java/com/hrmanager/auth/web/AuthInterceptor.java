package com.hrmanager.auth.web;

import com.hrmanager.common.SessionKeys;
import com.hrmanager.common.LoginUser;
import com.hrmanager.common.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmanager.auth.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.util.LinkedHashMap;
import java.util.Map;
import java.nio.charset.StandardCharsets;

/** 所有接口的登录和权限检查. */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    /** 管理接口路径前缀到所需权限. 不在表里的 /api/internal/admin/ 路径一律拒绝. */
    private static final Map<String, String> ADMIN_PERMISSIONS = new LinkedHashMap<>();

    static {
        ADMIN_PERMISSIONS.put("/api/internal/admin/attendance", "admin-attendance");
        ADMIN_PERMISSIONS.put("/api/internal/admin/notices", "admin-notice");
        ADMIN_PERMISSIONS.put("/api/internal/admin/wecom", "admin-notice");
        ADMIN_PERMISSIONS.put("/api/internal/admin/templates", "admin-template");
        ADMIN_PERMISSIONS.put("/api/internal/admin/departments", "admin-dept");
        ADMIN_PERMISSIONS.put("/api/internal/admin/roles", "admin-role");
        ADMIN_PERMISSIONS.put("/api/internal/admin/menus", "admin-role");
        ADMIN_PERMISSIONS.put("/api/internal/admin/users", "admin-user");
        ADMIN_PERMISSIONS.put("/api/internal/admin/transfers", "admin-transfer");
    }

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
                && !path.equals("/api/internal/auth/change-password")
                && !path.equals("/api/external/auth/me")
                && !path.equals("/api/internal/auth/logout")) {
            write(response, HttpServletResponse.SC_FORBIDDEN, "请先修改初始密码");
            return false;
        }
        if (path.startsWith("/api/internal/admin/")) {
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
        return ADMIN_PERMISSIONS.entrySet().stream()
                .filter(entry -> path.startsWith(entry.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }

    private void write(HttpServletResponse response, int status, String message) throws Exception {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.error(message)));
    }
}
