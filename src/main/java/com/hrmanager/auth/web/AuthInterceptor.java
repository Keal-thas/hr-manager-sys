package com.hrmanager.auth.web;

import com.hrmanager.common.SessionKeys;
import com.hrmanager.common.LoginUser;
import com.hrmanager.common.ApiResponse;
import com.hrmanager.common.RequiresPermission;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmanager.auth.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;

/** 所有接口的登录和权限检查. */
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
                && !path.equals("/api/internal/auth/change-password")
                && !path.equals("/api/external/auth/me")
                && !path.equals("/api/internal/auth/logout")) {
            write(response, HttpServletResponse.SC_FORBIDDEN, "请先修改初始密码");
            return false;
        }
        String required = requiredPermission(handler);
        if (required == null) {
            if (path.startsWith("/api/internal/admin/")) {
                write(response, HttpServletResponse.SC_FORBIDDEN, "无权限操作");
                return false;
            }
        } else if (!user.getPermissions().contains(required)) {
            write(response, HttpServletResponse.SC_FORBIDDEN, "无权限操作");
            return false;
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

    private String requiredPermission(Object handler) {
        if (!(handler instanceof HandlerMethod)) {
            return null;
        }
        HandlerMethod method = (HandlerMethod) handler;
        RequiresPermission permission = method.getMethodAnnotation(RequiresPermission.class);
        if (permission == null) {
            permission = method.getBeanType().getAnnotation(RequiresPermission.class);
        }
        return permission == null ? null : permission.value();
    }

    private void write(HttpServletResponse response, int status, String message) throws Exception {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.error(message)));
    }
}
