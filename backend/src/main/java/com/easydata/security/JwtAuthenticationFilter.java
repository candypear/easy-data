package com.easydata.security;

import com.easydata.exception.BusinessException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * JWT Access Token 认证过滤器（校验签名、会话未吊销、用户启用及 tokenVersion 一致性）
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtTokenProvider jwtTokenProvider;
    private final AuthSessionCache authSessionCache;

    public JwtAuthenticationFilter(JwtTokenProvider jwtTokenProvider,
                                   AuthSessionCache authSessionCache) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.authSessionCache = authSessionCache;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = resolveToken(request);
        if (StringUtils.hasText(token)) {
            try {
                JwtTokenProvider.JwtPayload payload = jwtTokenProvider.parseToken(token);
                if (JwtTokenProvider.TOKEN_TYPE_ACCESS.equals(payload.getTokenType())
                        && authSessionCache.isSessionActive(payload.getSessionId())) {
                    AuthSessionCache.UserAuthSnapshot snapshot = authSessionCache.getUserAuthSnapshot(payload.getUserId());
                    if (snapshot != null
                            && Integer.valueOf(1).equals(snapshot.getStatus())
                            && payload.getTokenVersion().equals(snapshot.getTokenVersion())) {
                        LoginUser loginUser = new LoginUser(
                                snapshot.getUserId(),
                                snapshot.getUsername(),
                                snapshot.getRealName(),
                                snapshot.getDeptId(),
                                snapshot.getTokenVersion(),
                                payload.getSessionId(),
                                snapshot.getRoleCodes(),
                                snapshot.getPermissions(),
                                snapshot.isSuperAdmin()
                        );
                        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
                        for (String roleCode : snapshot.getRoleCodes()) {
                            authorities.add(new SimpleGrantedAuthority("ROLE_" + roleCode));
                        }
                        for (String perm : snapshot.getPermissions()) {
                            authorities.add(new SimpleGrantedAuthority(perm));
                        }
                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(loginUser, null, authorities);
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    }
                }
            } catch (BusinessException ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(header) && header.startsWith(BEARER_PREFIX)) {
            return header.substring(BEARER_PREFIX.length()).trim();
        }
        // SSE 流订阅或浏览器下载直连兼容（仅当请求头未携带 Bearer 时）
        String uri = request.getRequestURI();
        if (uri != null && (uri.endsWith("/stream") || uri.endsWith("/download"))) {
            String queryToken = request.getParameter("token");
            if (StringUtils.hasText(queryToken)) {
                return queryToken.trim();
            }
        }
        return null;
    }
}
