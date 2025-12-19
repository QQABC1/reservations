package com.reservation.interceptor;

import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.UUID;

@Component
@Order(1) // 优先级最高，确保最先执行
public class TraceIdFilter implements Filter {

    private static final String TRACE_ID_KEY = "traceId";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        try {
            // 1. 生成 UUID
            String traceId = UUID.randomUUID().toString().replace("-", "");

            // 2. 放入 MDC，后续所有日志都会自动带上这个 ID
            MDC.put(TRACE_ID_KEY, traceId);

            // (可选) 也可以放入 HttpServletResponse Header，方便前端拿去查问题
            // ((HttpServletResponse) response).setHeader(TRACE_ID_KEY, traceId);

            chain.doFilter(request, response);
        } finally {
            // 3. 极其重要：请求结束后清理 MDC，防止线程复用导致数据污染
            MDC.remove(TRACE_ID_KEY);
        }
    }
}