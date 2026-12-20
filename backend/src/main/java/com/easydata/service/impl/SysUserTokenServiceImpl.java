package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.easydata.common.ResultCode;
import com.easydata.entity.SysUser;
import com.easydata.entity.SysUserToken;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.SysUserMapper;
import com.easydata.mapper.SysUserTokenMapper;
import com.easydata.security.AuthSessionCache;
import com.easydata.security.JwtTokenProvider;
import com.easydata.service.SysUserTokenService;
import com.easydata.vo.TokenPairVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 用户 Refresh Token 会话服务实现类（MySQL SHA-256 哈希 + Caffeine 协同）
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class SysUserTokenServiceImpl extends ServiceImpl<SysUserTokenMapper, SysUserToken> implements SysUserTokenService {

    private final JwtTokenProvider jwtTokenProvider;
    private final AuthSessionCache authSessionCache;
    private final SysUserMapper sysUserMapper;

    public SysUserTokenServiceImpl(JwtTokenProvider jwtTokenProvider,
                                   AuthSessionCache authSessionCache,
                                   SysUserMapper sysUserMapper) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.authSessionCache = authSessionCache;
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TokenPairVO issueTokenPair(SysUser user, String clientIp, String userAgent) {
        LocalDateTime expireTime = LocalDateTime.now().plusSeconds(jwtTokenProvider.getRefreshTokenExpireSeconds());
        String placeholderHash = jwtTokenProvider.sha256Hex("pending-" + user.getId() + "-" + UUID.randomUUID());

        SysUserToken tokenEntity = new SysUserToken();
        tokenEntity.setUserId(user.getId());
        tokenEntity.setTokenHash(placeholderHash);
        tokenEntity.setExpireTime(expireTime);
        tokenEntity.setRevoked(0);
        tokenEntity.setClientIp(clientIp);
        tokenEntity.setUserAgent(userAgent);
        save(tokenEntity);

        Long sessionId = tokenEntity.getId();
        String accessToken = jwtTokenProvider.generateAccessToken(
                user.getId(), user.getUsername(), user.getTokenVersion(), sessionId);
        String refreshToken = jwtTokenProvider.generateRefreshToken(
                user.getId(), user.getUsername(), user.getTokenVersion(), sessionId);

        tokenEntity.setTokenHash(jwtTokenProvider.sha256Hex(refreshToken));
        updateById(tokenEntity);

        authSessionCache.markSessionActive(sessionId);
        return new TokenPairVO(accessToken, refreshToken);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TokenPairVO rotateRefreshToken(String refreshToken, String clientIp, String userAgent) {
        JwtTokenProvider.JwtPayload payload = jwtTokenProvider.parseToken(refreshToken);
        if (!JwtTokenProvider.TOKEN_TYPE_REFRESH.equals(payload.getTokenType())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "非法的刷新令牌类型");
        }

        String tokenHash = jwtTokenProvider.sha256Hex(refreshToken);
        SysUserToken stored = getOne(new LambdaQueryWrapper<SysUserToken>()
                .eq(SysUserToken::getTokenHash, tokenHash));
        if (stored == null
                || !stored.getId().equals(payload.getSessionId())
                || !stored.getUserId().equals(payload.getUserId())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "刷新令牌不存在或已失效");
        }
        if (!Integer.valueOf(0).equals(stored.getRevoked())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "刷新令牌已被吊销，请重新登录");
        }
        if (stored.getExpireTime() == null || !stored.getExpireTime().isAfter(LocalDateTime.now())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "刷新令牌已过期，请重新登录");
        }

        SysUser user = sysUserMapper.selectById(stored.getUserId());
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "账号已停用或不存在");
        }
        if (!user.getTokenVersion().equals(payload.getTokenVersion())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "登录凭证已失效，请重新登录");
        }

        // 条件更新确保并发下同一 Refresh Token 只能成功轮换一次
        LocalDateTime now = LocalDateTime.now();
        boolean revokedOld = update(new LambdaUpdateWrapper<SysUserToken>()
                .eq(SysUserToken::getId, stored.getId())
                .eq(SysUserToken::getRevoked, 0)
                .set(SysUserToken::getRevoked, 1)
                .set(SysUserToken::getRevokedAt, now));
        if (!revokedOld) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "刷新令牌已被使用，请重新登录");
        }
        authSessionCache.markSessionRevoked(stored.getId());

        return issueTokenPair(user, clientIp, userAgent);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void revokeSession(Long sessionId) {
        if (sessionId == null) {
            return;
        }
        update(new LambdaUpdateWrapper<SysUserToken>()
                .eq(SysUserToken::getId, sessionId)
                .eq(SysUserToken::getRevoked, 0)
                .set(SysUserToken::getRevoked, 1)
                .set(SysUserToken::getRevokedAt, LocalDateTime.now()));
        authSessionCache.markSessionRevoked(sessionId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void revokeByRefreshToken(String refreshToken) {
        if (!StringUtils.hasText(refreshToken)) {
            return;
        }
        String tokenHash = jwtTokenProvider.sha256Hex(refreshToken);
        SysUserToken stored = getOne(new LambdaQueryWrapper<SysUserToken>()
                .eq(SysUserToken::getTokenHash, tokenHash));
        if (stored != null) {
            revokeSession(stored.getId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void revokeAllUserSessions(Long userId) {
        if (userId == null) {
            return;
        }
        List<SysUserToken> activeTokens = list(new LambdaQueryWrapper<SysUserToken>()
                .eq(SysUserToken::getUserId, userId)
                .eq(SysUserToken::getRevoked, 0));
        if (!activeTokens.isEmpty()) {
            LocalDateTime now = LocalDateTime.now();
            update(new LambdaUpdateWrapper<SysUserToken>()
                    .eq(SysUserToken::getUserId, userId)
                    .eq(SysUserToken::getRevoked, 0)
                    .set(SysUserToken::getRevoked, 1)
                    .set(SysUserToken::getRevokedAt, now));
            for (SysUserToken token : activeTokens) {
                authSessionCache.markSessionRevoked(token.getId());
            }
        }
        authSessionCache.evictUser(userId);
    }
}
