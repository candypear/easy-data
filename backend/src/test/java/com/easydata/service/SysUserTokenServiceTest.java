package com.easydata.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.easydata.common.ResultCode;
import com.easydata.entity.SysUser;
import com.easydata.entity.SysUserToken;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.SysUserMapper;
import com.easydata.mapper.SysUserTokenMapper;
import com.easydata.security.AuthSessionCache;
import com.easydata.security.JwtProperties;
import com.easydata.security.JwtTokenProvider;
import com.easydata.service.impl.SysUserTokenServiceImpl;
import com.easydata.vo.TokenPairVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Refresh Token 轮换、过期刷新与吊销拦截单元测试
 *
 * @author wzq
 * @date 2026-12-20
 */
class SysUserTokenServiceTest {

    private JwtTokenProvider jwtTokenProvider;
    private AuthSessionCache authSessionCache;
    private SysUserMapper sysUserMapper;
    private SysUserTokenMapper sysUserTokenMapper;
    private SysUserTokenServiceImpl tokenService;

    @BeforeAll
    static void initMybatisMeta() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), SysUserToken.class);
    }

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties();
        props.setSecret("UnitTestRefreshSecretKeyWithMoreThan32BytesLength2026!!");
        props.setAccessTokenExpireSeconds(3600);
        props.setRefreshTokenExpireSeconds(86400);
        jwtTokenProvider = new JwtTokenProvider(props);
        authSessionCache = mock(AuthSessionCache.class);
        sysUserMapper = mock(SysUserMapper.class);
        sysUserTokenMapper = mock(SysUserTokenMapper.class);
        tokenService = new SysUserTokenServiceImpl(jwtTokenProvider, authSessionCache, sysUserMapper);
        ReflectionTestUtils.setField(tokenService, "baseMapper", sysUserTokenMapper);
    }

    @Test
    void shouldRotateRefreshTokenAndRevokeOldSession() {
        SysUser user = buildActiveUser(1L, "admin", 1);
        String oldRefresh = jwtTokenProvider.generateRefreshToken(1L, "admin", 1, 10L);
        SysUserToken stored = new SysUserToken();
        stored.setId(10L);
        stored.setUserId(1L);
        stored.setTokenHash(jwtTokenProvider.sha256Hex(oldRefresh));
        stored.setRevoked(0);
        stored.setExpireTime(LocalDateTime.now().plusHours(12));

        when(sysUserTokenMapper.selectOne(any(Wrapper.class), any(Boolean.class))).thenReturn(stored);
        when(sysUserMapper.selectById(1L)).thenReturn(user);
        when(sysUserTokenMapper.update(any(), any(Wrapper.class))).thenReturn(1);
        doAnswer(inv -> {
            SysUserToken inserted = inv.getArgument(0);
            inserted.setId(11L);
            return 1;
        }).when(sysUserTokenMapper).insert(any(SysUserToken.class));
        when(sysUserTokenMapper.updateById(any(SysUserToken.class))).thenReturn(1);

        TokenPairVO rotated = tokenService.rotateRefreshToken(oldRefresh, "127.0.0.1", "JUnit");

        assertNotNull(rotated.getAccessToken());
        assertNotNull(rotated.getRefreshToken());
        assertNotEquals(oldRefresh, rotated.getRefreshToken());
        verify(authSessionCache).markSessionRevoked(10L);
        verify(authSessionCache).markSessionActive(11L);
    }

    @Test
    void shouldRejectRevokedRefreshTokenReplay() {
        String revokedRefresh = jwtTokenProvider.generateRefreshToken(1L, "admin", 1, 10L);
        SysUserToken stored = new SysUserToken();
        stored.setId(10L);
        stored.setUserId(1L);
        stored.setTokenHash(jwtTokenProvider.sha256Hex(revokedRefresh));
        stored.setRevoked(1);
        stored.setExpireTime(LocalDateTime.now().plusHours(12));

        when(sysUserTokenMapper.selectOne(any(Wrapper.class), any(Boolean.class))).thenReturn(stored);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> tokenService.rotateRefreshToken(revokedRefresh, "127.0.0.1", "JUnit"));
        assertEquals(ResultCode.UNAUTHORIZED.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectExpiredDbRefreshToken() {
        String refresh = jwtTokenProvider.generateRefreshToken(1L, "admin", 1, 10L);
        SysUserToken stored = new SysUserToken();
        stored.setId(10L);
        stored.setUserId(1L);
        stored.setTokenHash(jwtTokenProvider.sha256Hex(refresh));
        stored.setRevoked(0);
        stored.setExpireTime(LocalDateTime.now().minusMinutes(1));

        when(sysUserTokenMapper.selectOne(any(Wrapper.class), any(Boolean.class))).thenReturn(stored);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> tokenService.rotateRefreshToken(refresh, "127.0.0.1", "JUnit"));
        assertEquals(ResultCode.UNAUTHORIZED.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectRefreshWhenTokenVersionChangedAfterPasswordReset() {
        SysUser user = buildActiveUser(1L, "admin", 2);
        String oldVersionRefresh = jwtTokenProvider.generateRefreshToken(1L, "admin", 1, 10L);
        SysUserToken stored = new SysUserToken();
        stored.setId(10L);
        stored.setUserId(1L);
        stored.setTokenHash(jwtTokenProvider.sha256Hex(oldVersionRefresh));
        stored.setRevoked(0);
        stored.setExpireTime(LocalDateTime.now().plusHours(12));

        when(sysUserTokenMapper.selectOne(any(Wrapper.class), any(Boolean.class))).thenReturn(stored);
        when(sysUserMapper.selectById(1L)).thenReturn(user);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> tokenService.rotateRefreshToken(oldVersionRefresh, "127.0.0.1", "JUnit"));
        assertEquals(ResultCode.UNAUTHORIZED.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectAccessTokenPassedToRefreshEndpoint() {
        String accessToken = jwtTokenProvider.generateAccessToken(1L, "admin", 1, 10L);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> tokenService.rotateRefreshToken(accessToken, "127.0.0.1", "JUnit"));
        assertEquals(ResultCode.UNAUTHORIZED.getCode(), ex.getCode());
    }

    private SysUser buildActiveUser(Long id, String username, Integer tokenVersion) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setUsername(username);
        user.setRealName("陈明远");
        user.setDeptId(1L);
        user.setStatus(1);
        user.setTokenVersion(tokenVersion);
        return user;
    }
}
