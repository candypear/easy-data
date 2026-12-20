package com.easydata.security;

import com.easydata.common.Result;
import com.easydata.common.ResultCode;
import com.easydata.exception.BusinessException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * JWT 鉴权过滤器、过期/吊销拦截与 Filter 层 HTTP 200 JSON 协议单元测试
 *
 * @author wzq
 * @date 2026-12-20
 */
class JwtAuthSecurityTest {

    private JwtTokenProvider jwtTokenProvider;
    private AuthSessionCache authSessionCache;
    private JwtAuthenticationFilter filter;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties();
        props.setSecret("UnitTestJwtSecretKeyWithMoreThan32BytesLength2026!!");
        props.setAccessTokenExpireSeconds(3600);
        props.setRefreshTokenExpireSeconds(86400);
        jwtTokenProvider = new JwtTokenProvider(props);
        authSessionCache = mock(AuthSessionCache.class);
        filter = new JwtAuthenticationFilter(jwtTokenProvider, authSessionCache);
        objectMapper = new ObjectMapper();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldRejectExpiredAccessToken() {
        JwtProperties expiredProps = new JwtProperties();
        expiredProps.setSecret("UnitTestJwtSecretKeyWithMoreThan32BytesLength2026!!");
        expiredProps.setAccessTokenExpireSeconds(-10);
        JwtTokenProvider expiredProvider = new JwtTokenProvider(expiredProps);

        String expiredToken = expiredProvider.generateAccessToken(1L, "admin", 1, 100L);
        BusinessException ex = assertThrows(BusinessException.class, () -> jwtTokenProvider.parseToken(expiredToken));
        assertEquals(ResultCode.UNAUTHORIZED.getCode(), ex.getCode());
    }

    @Test
    void shouldAuthenticateValidTokenAndBlockRevokedOrBumpedVersion() throws Exception {
        String token = jwtTokenProvider.generateAccessToken(1L, "admin", 1, 88L);
        AuthSessionCache.UserAuthSnapshot activeSnapshot = new AuthSessionCache.UserAuthSnapshot(
                1L, "admin", "陈明远", 1L, 1, 1, Set.of("SUPER_ADMIN"), Set.of("*:*:*"), true);

        // 1. 正常有效令牌放行
        when(authSessionCache.isSessionActive(88L)).thenReturn(true);
        when(authSessionCache.getUserAuthSnapshot(1L)).thenReturn(activeSnapshot);

        MockHttpServletRequest req1 = new MockHttpServletRequest();
        req1.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        FilterChain noopChain = (request, response) -> { };
        filter.doFilter(req1, new MockHttpServletResponse(), noopChain);
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        LoginUser principal = (LoginUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        assertEquals(1L, principal.getUserId());
        assertEquals(88L, principal.getSessionId());

        // 2. 会话被登出吊销后，即使 AccessToken 未过期也立即拦截
        SecurityContextHolder.clearContext();
        when(authSessionCache.isSessionActive(88L)).thenReturn(false);
        filter.doFilter(req1, new MockHttpServletResponse(), noopChain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());

        // 3. 改密/强退导致 token_version 递增后立即拦截
        SecurityContextHolder.clearContext();
        when(authSessionCache.isSessionActive(88L)).thenReturn(true);
        AuthSessionCache.UserAuthSnapshot bumpedSnapshot = new AuthSessionCache.UserAuthSnapshot(
                1L, "admin", "陈明远", 1L, 1, 2, Set.of("SUPER_ADMIN"), Set.of("*:*:*"), true);
        when(authSessionCache.getUserAuthSnapshot(1L)).thenReturn(bumpedSnapshot);
        filter.doFilter(req1, new MockHttpServletResponse(), noopChain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());

        // 4. 用户被禁用（status = 0）后立即拦截
        SecurityContextHolder.clearContext();
        AuthSessionCache.UserAuthSnapshot disabledSnapshot = new AuthSessionCache.UserAuthSnapshot(
                1L, "admin", "陈明远", 1L, 0, 1, Set.of("SUPER_ADMIN"), Set.of("*:*:*"), true);
        when(authSessionCache.getUserAuthSnapshot(1L)).thenReturn(disabledSnapshot);
        filter.doFilter(req1, new MockHttpServletResponse(), noopChain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void shouldReturnHttp200WithResultJsonInSecurityFilterHandlers() throws Exception {
        JsonAuthenticationEntryPoint entryPoint = new JsonAuthenticationEntryPoint(objectMapper);
        MockHttpServletResponse unauthRes = new MockHttpServletResponse();
        entryPoint.commence(new MockHttpServletRequest(), unauthRes, new InsufficientAuthenticationException("no auth"));
        assertEquals(200, unauthRes.getStatus());
        Result<?> unauthBody = objectMapper.readValue(unauthRes.getContentAsString(), Result.class);
        assertEquals(401, unauthBody.getCode());
        assertNull(unauthBody.getData());

        JsonAccessDeniedHandler deniedHandler = new JsonAccessDeniedHandler(objectMapper);
        MockHttpServletResponse deniedRes = new MockHttpServletResponse();
        deniedHandler.handle(new MockHttpServletRequest(), deniedRes, new AccessDeniedException("denied"));
        assertEquals(200, deniedRes.getStatus());
        Result<?> deniedBody = objectMapper.readValue(deniedRes.getContentAsString(), Result.class);
        assertEquals(403, deniedBody.getCode());
        assertNull(deniedBody.getData());
    }
}
