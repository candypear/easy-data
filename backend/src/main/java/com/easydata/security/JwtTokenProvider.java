package com.easydata.security;

import com.easydata.common.ResultCode;
import com.easydata.exception.BusinessException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * JWT 双 Token 签发、校验与 SHA-256 摘要工具
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
public class JwtTokenProvider {

    /** Access Token 类型标识 */
    public static final String TOKEN_TYPE_ACCESS = "access";

    /** Refresh Token 类型标识 */
    public static final String TOKEN_TYPE_REFRESH = "refresh";

    private static final String CLAIM_UID = "uid";
    private static final String CLAIM_TV = "tv";
    private static final String CLAIM_SID = "sid";
    private static final String CLAIM_TYP = "typ";

    private final JwtProperties jwtProperties;
    private final SecretKey secretKey;

    public JwtTokenProvider(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
        byte[] keyBytes = jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException("easydata.jwt.secret 长度不得少于 32 字节");
        }
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * 签发 Access Token
     *
     * @param userId       用户ID
     * @param username     登录账号
     * @param tokenVersion 令牌版本号
     * @param sessionId    会话ID（sys_user_token.id）
     * @return JWT 字符串
     */
    public String generateAccessToken(Long userId, String username, Integer tokenVersion, Long sessionId) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(jwtProperties.getAccessTokenExpireSeconds());
        return Jwts.builder()
                .id(UUID.randomUUID().toString().replace("-", ""))
                .subject(username)
                .claim(CLAIM_UID, userId)
                .claim(CLAIM_TV, tokenVersion)
                .claim(CLAIM_SID, sessionId)
                .claim(CLAIM_TYP, TOKEN_TYPE_ACCESS)
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(secretKey)
                .compact();
    }

    /**
     * 签发 Refresh Token
     *
     * @param userId       用户ID
     * @param username     登录账号
     * @param tokenVersion 令牌版本号
     * @param sessionId    会话ID（sys_user_token.id）
     * @return JWT 字符串
     */
    public String generateRefreshToken(Long userId, String username, Integer tokenVersion, Long sessionId) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(jwtProperties.getRefreshTokenExpireSeconds());
        return Jwts.builder()
                .id(UUID.randomUUID().toString().replace("-", ""))
                .subject(username)
                .claim(CLAIM_UID, userId)
                .claim(CLAIM_TV, tokenVersion)
                .claim(CLAIM_SID, sessionId)
                .claim(CLAIM_TYP, TOKEN_TYPE_REFRESH)
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(secretKey)
                .compact();
    }

    /**
     * 解析并验签 JWT
     *
     * @param token 令牌字符串
     * @return 结构化载荷
     */
    public JwtPayload parseToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            Long userId = toLong(claims.get(CLAIM_UID));
            Integer tokenVersion = toInteger(claims.get(CLAIM_TV));
            Long sessionId = toLong(claims.get(CLAIM_SID));
            String tokenType = claims.get(CLAIM_TYP, String.class);
            String username = claims.getSubject();
            if (userId == null || tokenVersion == null || sessionId == null || tokenType == null) {
                throw new BusinessException(ResultCode.UNAUTHORIZED);
            }
            return new JwtPayload(userId, username, tokenVersion, sessionId, tokenType);
        } catch (ExpiredJwtException e) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "登录已过期，请重新登录");
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "无效的认证令牌");
        }
    }

    /**
     * 计算字符串的 SHA-256 十六进制摘要（用于存储 Refresh Token 哈希）
     *
     * @param raw 原始字符串
     * @return 64 位小写十六进制哈希
     */
    public String sha256Hex(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16));
                sb.append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 算法不可用", e);
        }
    }

    public long getRefreshTokenExpireSeconds() {
        return jwtProperties.getRefreshTokenExpireSeconds();
    }

    private Long toLong(Object val) {
        if (val instanceof Number number) {
            return number.longValue();
        }
        return null;
    }

    private Integer toInteger(Object val) {
        if (val instanceof Number number) {
            return number.intValue();
        }
        return null;
    }

    /**
     * 解析后的 JWT 载荷
     */
    public static class JwtPayload {

        private final Long userId;
        private final String username;
        private final Integer tokenVersion;
        private final Long sessionId;
        private final String tokenType;

        public JwtPayload(Long userId, String username, Integer tokenVersion, Long sessionId, String tokenType) {
            this.userId = userId;
            this.username = username;
            this.tokenVersion = tokenVersion;
            this.sessionId = sessionId;
            this.tokenType = tokenType;
        }

        public Long getUserId() {
            return userId;
        }

        public String getUsername() {
            return username;
        }

        public Integer getTokenVersion() {
            return tokenVersion;
        }

        public Long getSessionId() {
            return sessionId;
        }

        public String getTokenType() {
            return tokenType;
        }
    }
}
