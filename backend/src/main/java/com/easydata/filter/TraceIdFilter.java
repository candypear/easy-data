package com.easydata.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 请求链路追踪 ID 过滤器：统一通过 HTTP 响应头 X-Trace-Id 传递，禁止写入 Result JSON
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdFilter extends OncePerRequestFilter {

    /** 追踪 ID 请求/响应头名 */
    public static final String TRACE_ID_HEADER = "X-Trace-Id";

    /** SLF4J MDC 键名 */
    public static final String TRACE_ID_MDC_KEY = "traceId";

    /** 合法外部 TraceId 格式校验，避免响应头注入 */
    private static final Pattern SAFE_TRACE_ID_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{8,64}$");

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String incomingTraceId = request.getHeader(TRACE_ID_HEADER);
        String traceId = (StringUtils.hasText(incomingTraceId) && SAFE_TRACE_ID_PATTERN.matcher(incomingTraceId).matches())
                ? incomingTraceId
                : UUID.randomUUID().toString().replace("-", "");
        MDC.put(TRACE_ID_MDC_KEY, traceId);
        response.setHeader(TRACE_ID_HEADER, traceId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(TRACE_ID_MDC_KEY);
        }
    }
}
