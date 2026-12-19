package com.easydata.common;

import com.easydata.exception.BusinessException;
import com.easydata.filter.TraceIdFilter;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 基础协议与链路追踪过滤器单元测试
 *
 * @author wzq
 * @date 2026-12-20
 */
class ResultTest {

    @Test
    void shouldCreateSuccessAndFailureResults() {
        Result<Void> emptySuccess = Result.success();
        assertEquals(200, emptySuccess.getCode());
        assertEquals("操作成功", emptySuccess.getMessage());
        assertNull(emptySuccess.getData());

        Result<String> dataSuccess = Result.success("ok");
        assertEquals(200, dataSuccess.getCode());
        assertEquals("ok", dataSuccess.getData());

        Result<Void> businessFail = Result.fail("自定义失败");
        assertEquals(500, businessFail.getCode());
        assertEquals("自定义失败", businessFail.getMessage());
        assertNull(businessFail.getData());

        Result<Void> codeFail = Result.fail(ResultCode.UNAUTHORIZED);
        assertEquals(401, codeFail.getCode());
        assertEquals("未登录或登录已过期", codeFail.getMessage());
        assertNull(codeFail.getData());

        BusinessException ex = new BusinessException(ResultCode.FORBIDDEN);
        assertEquals(403, ex.getCode());
        assertEquals("无访问权限", ex.getMessage());
    }

    @Test
    void shouldPropagateAndCleanTraceIdHeader() throws Exception {
        TraceIdFilter filter = new TraceIdFilter();
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> mdcInside = new AtomicReference<>();
        FilterChain chain = (req, res) -> mdcInside.set(MDC.get(TraceIdFilter.TRACE_ID_MDC_KEY));

        filter.doFilter(request, response, chain);

        String headerTraceId = response.getHeader(TraceIdFilter.TRACE_ID_HEADER);
        assertNotNull(headerTraceId);
        assertTrue(headerTraceId.length() >= 16);
        assertEquals(headerTraceId, mdcInside.get());
        assertNull(MDC.get(TraceIdFilter.TRACE_ID_MDC_KEY));
    }
}
