package com.hrmanager.common;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 每个 /api 请求: 生成或沿用 trace_id 写入 MDC 和响应头 X-Trace-Id, 并记录一行请求日志.
 *
 * <ul>
 *   <li>trace_id 优先取请求头 traceparent (W3C 格式), 其次沿用 MDC 里已有的值 (OpenTelemetry Agent 注入), 否则随机生成.</li>
 *   <li>POST 是写操作, 全部记到 audit 日志: 操作人, 路径, 查询参数, 状态码, 耗时. 不记请求体, 避免带出密码和个人信息.</li>
 *   <li>GET 只记失败 (状态码 >= 400) 和慢请求, 避免刷屏.</li>
 * </ul>
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestLogFilter extends OncePerRequestFilter {

    public static final String TRACE_ID = "trace_id";
    public static final String TRACE_HEADER = "X-Trace-Id";

    private static final Logger AUDIT = LoggerFactory.getLogger("audit");
    private static final Pattern TRACEPARENT = Pattern.compile("^00-([0-9a-f]{32})-[0-9a-f]{16}-[0-9a-f]{2}$");
    private static final long SLOW_MILLIS = 1000L;
    private static final int MAX_QUERY_LENGTH = 200;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean created = false;
        String traceId = MDC.get(TRACE_ID);
        if (traceId == null) {
            traceId = resolveTraceId(request);
            MDC.put(TRACE_ID, traceId);
            created = true;
        }
        response.setHeader(TRACE_HEADER, traceId);
        long start = System.currentTimeMillis();
        boolean failed = false;
        try {
            chain.doFilter(request, response);
        } catch (ServletException | IOException | RuntimeException ex) {
            // 异常直接穿出过滤器链时响应状态还没设置, 按 500 记录
            failed = true;
            throw ex;
        } finally {
            logRequest(request, response, failed, System.currentTimeMillis() - start);
            if (created) {
                MDC.remove(TRACE_ID);
            }
        }
    }

    private void logRequest(HttpServletRequest request, HttpServletResponse response, boolean failed, long millis) {
        int status = failed && response.getStatus() < HttpServletResponse.SC_BAD_REQUEST
                ? HttpServletResponse.SC_INTERNAL_SERVER_ERROR : response.getStatus();
        boolean write = "POST".equalsIgnoreCase(request.getMethod());
        // GET 的 401 是前端启动时探测登录状态的正常结果, 不记
        boolean expected = !write && status == HttpServletResponse.SC_UNAUTHORIZED;
        if (!write && (status < 400 || expected) && millis < SLOW_MILLIS) {
            return;
        }
        String user = "-";
        Object value = request.getAttribute(SessionKeys.LOGIN_USER);
        if (value instanceof LoginUser) {
            user = ((LoginUser) value).getEmployeeNo();
        }
        String query = write ? query(request) : "";
        String line = "user={} ip={} {} {}{} status={} cost={}ms";
        Object[] args = {user, request.getRemoteAddr(), request.getMethod(), request.getRequestURI(),
                query, status, millis};
        if (write) {
            if (status >= 500) {
                AUDIT.error(line, args);
            } else if (status >= 400) {
                AUDIT.warn(line, args);
            } else {
                AUDIT.info(line, args);
            }
        } else if (status >= 500) {
            log.error(line, args);
        } else {
            log.warn(line, args);
        }
    }

    private static String query(HttpServletRequest request) {
        String query = request.getQueryString();
        if (query == null || query.isEmpty()) {
            return "";
        }
        return "?" + (query.length() > MAX_QUERY_LENGTH ? query.substring(0, MAX_QUERY_LENGTH) : query);
    }

    private static String resolveTraceId(HttpServletRequest request) {
        String header = request.getHeader("traceparent");
        if (header != null) {
            Matcher matcher = TRACEPARENT.matcher(header.trim());
            if (matcher.matches()) {
                return matcher.group(1);
            }
        }
        return UUID.randomUUID().toString().replace("-", "");
    }
}
