package com.easydata.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.easydata.entity.SysUser;
import com.easydata.entity.SysUserToken;
import com.easydata.vo.TokenPairVO;

/**
 * 用户 Refresh Token 会话服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface SysUserTokenService extends IService<SysUserToken> {

    /**
     * 为登录用户签发新的双 Token 并落库 SHA-256 哈希
     *
     * @param user      用户实体
     * @param clientIp  客户端IP
     * @param userAgent 客户端UA
     * @return 双 Token 对
     */
    TokenPairVO issueTokenPair(SysUser user, String clientIp, String userAgent);

    /**
     * 使用旧 Refresh Token 轮换新双 Token（旧会话立即吊销）
     *
     * @param refreshToken 旧刷新令牌
     * @param clientIp     客户端IP
     * @param userAgent    客户端UA
     * @return 新双 Token 对
     */
    TokenPairVO rotateRefreshToken(String refreshToken, String clientIp, String userAgent);

    /**
     * 按会话ID吊销单个会话并同步更新 Caffeine 缓存
     *
     * @param sessionId 会话ID
     */
    void revokeSession(Long sessionId);

    /**
     * 按明文 Refresh Token 吊销对应会话
     *
     * @param refreshToken 刷新令牌
     */
    void revokeByRefreshToken(String refreshToken);

    /**
     * 吊销指定用户的全部活跃会话并驱逐鉴权缓存（改密、停用、重置密码、强退时调用）
     *
     * @param userId 用户ID
     */
    void revokeAllUserSessions(Long userId);
}
