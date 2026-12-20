package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.common.MenuTreeConverter;
import com.easydata.common.ResultCode;
import com.easydata.dto.ChangePasswordDTO;
import com.easydata.dto.LoginDTO;
import com.easydata.dto.LogoutDTO;
import com.easydata.dto.RefreshTokenDTO;
import com.easydata.dto.UpdateProfileDTO;
import com.easydata.entity.SysDept;
import com.easydata.entity.SysLoginLog;
import com.easydata.entity.SysMenu;
import com.easydata.entity.SysRole;
import com.easydata.entity.SysUser;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.SysDeptMapper;
import com.easydata.mapper.SysLoginLogMapper;
import com.easydata.mapper.SysMenuMapper;
import com.easydata.mapper.SysRoleMapper;
import com.easydata.mapper.SysUserMapper;
import com.easydata.security.AuthSessionCache;
import com.easydata.security.LoginUser;
import com.easydata.security.SecurityUtils;
import com.easydata.service.AuthService;
import com.easydata.service.SysAuditLogService;
import com.easydata.service.SysLoginLogService;
import com.easydata.service.SysUserTokenService;
import com.easydata.vo.AuthProfileVO;
import com.easydata.vo.LoginLogVO;
import com.easydata.vo.LoginVO;
import com.easydata.vo.MenuNodeVO;
import com.easydata.vo.TokenPairVO;
import com.easydata.vo.UserProfileVO;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 认证与个人会话服务实现类
 *
 * @author wzq
 * @date 2026-12-20
 */
@Service
public class AuthServiceImpl implements AuthService {

    private static final String SUPER_ADMIN_CODE = "SUPER_ADMIN";

    private final SysUserMapper sysUserMapper;
    private final SysDeptMapper sysDeptMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysMenuMapper sysMenuMapper;
    private final SysLoginLogMapper sysLoginLogMapper;
    private final SysUserTokenService sysUserTokenService;
    private final SysLoginLogService sysLoginLogService;
    private final SysAuditLogService sysAuditLogService;
    private final AuthSessionCache authSessionCache;
    private final PasswordEncoder passwordEncoder;

    public AuthServiceImpl(SysUserMapper sysUserMapper,
                           SysDeptMapper sysDeptMapper,
                           SysRoleMapper sysRoleMapper,
                           SysMenuMapper sysMenuMapper,
                           SysLoginLogMapper sysLoginLogMapper,
                           SysUserTokenService sysUserTokenService,
                           SysLoginLogService sysLoginLogService,
                           SysAuditLogService sysAuditLogService,
                           AuthSessionCache authSessionCache,
                           PasswordEncoder passwordEncoder) {
        this.sysUserMapper = sysUserMapper;
        this.sysDeptMapper = sysDeptMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysMenuMapper = sysMenuMapper;
        this.sysLoginLogMapper = sysLoginLogMapper;
        this.sysUserTokenService = sysUserTokenService;
        this.sysLoginLogService = sysLoginLogService;
        this.sysAuditLogService = sysAuditLogService;
        this.authSessionCache = authSessionCache;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO login(LoginDTO dto) {
        String username = dto.getUsername().trim();
        String clientIp = SecurityUtils.getClientIp();
        String userAgent = SecurityUtils.getUserAgent();

        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (user == null) {
            sysLoginLogService.recordLoginLog(null, username, 0, "账号或密码错误", clientIp, userAgent);
            throw new BusinessException("账号或密码错误");
        }
        if (!Integer.valueOf(1).equals(user.getStatus())) {
            sysLoginLogService.recordLoginLog(user.getId(), username, 0, "账号已停用", clientIp, userAgent);
            throw new BusinessException("账号已停用，请联系管理员");
        }
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            sysLoginLogService.recordLoginLog(user.getId(), username, 0, "账号或密码错误", clientIp, userAgent);
            throw new BusinessException("账号或密码错误");
        }

        LocalDateTime now = LocalDateTime.now();
        sysUserMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, user.getId())
                .set(SysUser::getLastLoginAt, now));
        user.setLastLoginAt(now);

        TokenPairVO tokenPair = sysUserTokenService.issueTokenPair(user, clientIp, userAgent);
        sysLoginLogService.recordLoginLog(user.getId(), username, 1, "登录成功", clientIp, userAgent);

        UserProfileVO profile = buildUserProfile(user);
        List<String> permissions = loadPermissions(user);
        List<MenuNodeVO> menus = loadMenus(user);

        LoginVO vo = new LoginVO();
        vo.setAccessToken(tokenPair.getAccessToken());
        vo.setRefreshToken(tokenPair.getRefreshToken());
        vo.setUser(profile);
        vo.setPermissions(permissions);
        vo.setMenus(menus);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TokenPairVO refresh(RefreshTokenDTO dto) {
        return sysUserTokenService.rotateRefreshToken(
                dto.getRefreshToken(),
                SecurityUtils.getClientIp(),
                SecurityUtils.getUserAgent()
        );
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void logout(LogoutDTO dto) {
        LoginUser loginUser = SecurityUtils.getLoginUserOrNull();
        if (loginUser != null) {
            sysUserTokenService.revokeSession(loginUser.getSessionId());
            authSessionCache.evictUser(loginUser.getUserId());
            sysAuditLogService.record("AUTH", "LOGOUT", "SESSION",
                    String.valueOf(loginUser.getSessionId()),
                    Map.of("username", loginUser.getUsername()),
                    "SUCCESS", null);
        }
        if (dto != null && StringUtils.hasText(dto.getRefreshToken())) {
            sysUserTokenService.revokeByRefreshToken(dto.getRefreshToken());
        }
    }

    @Override
    public AuthProfileVO getCurrentProfile() {
        SysUser user = requireActiveUser(SecurityUtils.getCurrentUserId());
        AuthProfileVO vo = new AuthProfileVO();
        vo.setUser(buildUserProfile(user));
        vo.setPermissions(loadPermissions(user));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserProfileVO updateCurrentProfile(UpdateProfileDTO dto) {
        SysUser user = requireActiveUser(SecurityUtils.getCurrentUserId());
        if (StringUtils.hasText(dto.getName())) {
            user.setRealName(dto.getName().trim());
        }
        if (dto.getPhone() != null) {
            user.setPhone(dto.getPhone().trim());
        }
        if (dto.getEmail() != null) {
            user.setEmail(dto.getEmail().trim());
        }
        if (dto.getAvatar() != null) {
            user.setAvatar(dto.getAvatar().trim());
        }
        sysUserMapper.updateById(user);
        authSessionCache.evictUser(user.getId());
        return buildUserProfile(user);
    }

    @Override
    public List<MenuNodeVO> getCurrentMenus() {
        SysUser user = requireActiveUser(SecurityUtils.getCurrentUserId());
        return loadMenus(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(ChangePasswordDTO dto) {
        SysUser user = requireActiveUser(SecurityUtils.getCurrentUserId());
        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BusinessException("当前密码不正确");
        }
        if (dto.getOldPassword().equals(dto.getNewPassword())) {
            throw new BusinessException("新密码不能与当前密码相同");
        }

        int nextVersion = (user.getTokenVersion() == null ? 1 : user.getTokenVersion()) + 1;
        sysUserMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, user.getId())
                .set(SysUser::getPassword, passwordEncoder.encode(dto.getNewPassword()))
                .set(SysUser::getTokenVersion, nextVersion));
        sysUserTokenService.revokeAllUserSessions(user.getId());
        sysAuditLogService.record("AUTH", "CHANGE_PASSWORD", "USER",
                String.valueOf(user.getId()),
                Map.of("username", user.getUsername(), "tokenVersion", nextVersion),
                "SUCCESS", null);
    }

    @Override
    public IPage<LoginLogVO> pageMyLoginLogs(Page<LoginLogVO> page) {
        Long userId = SecurityUtils.getCurrentUserId();
        Page<SysLoginLog> entityPage = new Page<>(page.getCurrent(), page.getSize());
        Page<SysLoginLog> result = sysLoginLogMapper.selectPage(entityPage, new LambdaQueryWrapper<SysLoginLog>()
                .eq(SysLoginLog::getUserId, userId)
                .orderByDesc(SysLoginLog::getCreateTime));

        Page<LoginLogVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        List<LoginLogVO> records = new ArrayList<>();
        for (SysLoginLog logItem : result.getRecords()) {
            records.add(toLoginLogVO(logItem));
        }
        voPage.setRecords(records);
        return voPage;
    }

    private SysUser requireActiveUser(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return user;
    }

    private UserProfileVO buildUserProfile(SysUser user) {
        SysDept dept = user.getDeptId() == null ? null : sysDeptMapper.selectById(user.getDeptId());
        List<SysRole> roles = sysRoleMapper.selectActiveRolesByUserId(user.getId());
        List<String> roleCodes = new ArrayList<>();
        List<String> roleNames = new ArrayList<>();
        for (SysRole role : roles) {
            roleCodes.add(role.getCode());
            roleNames.add(role.getName());
        }
        UserProfileVO vo = new UserProfileVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setName(user.getRealName());
        vo.setAvatar(user.getAvatar() == null ? "" : user.getAvatar());
        vo.setPhone(user.getPhone() == null ? "" : user.getPhone());
        vo.setEmail(user.getEmail() == null ? "" : user.getEmail());
        vo.setDeptId(user.getDeptId());
        vo.setDeptName(dept == null ? "" : dept.getName());
        vo.setRoleCodes(roleCodes);
        vo.setRoleNames(roleNames);
        vo.setLastLoginAt(user.getLastLoginAt());
        return vo;
    }

    private boolean isSuperAdmin(SysUser user, List<SysRole> roles) {
        if (Integer.valueOf(1).equals(user.getIsBuiltin())) {
            return true;
        }
        for (SysRole role : roles) {
            if (SUPER_ADMIN_CODE.equalsIgnoreCase(role.getCode())) {
                return true;
            }
        }
        return false;
    }

    private List<String> loadPermissions(SysUser user) {
        List<SysRole> roles = sysRoleMapper.selectActiveRolesByUserId(user.getId());
        Set<String> perms = new LinkedHashSet<>();
        boolean superAdmin = isSuperAdmin(user, roles);
        if (superAdmin) {
            perms.add("*:*:*");
        }
        List<SysMenu> menus = superAdmin
                ? sysMenuMapper.selectList(new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getStatus, 1))
                : sysMenuMapper.selectActiveMenusByUserId(user.getId());
        for (SysMenu menu : menus) {
            if (StringUtils.hasText(menu.getPermission())) {
                perms.add(menu.getPermission().trim());
            }
        }
        return new ArrayList<>(perms);
    }

    private List<MenuNodeVO> loadMenus(SysUser user) {
        List<SysRole> roles = sysRoleMapper.selectActiveRolesByUserId(user.getId());
        boolean superAdmin = isSuperAdmin(user, roles);
        List<SysMenu> menus = superAdmin
                ? sysMenuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getStatus, 1)
                .orderByAsc(SysMenu::getSortNo)
                .orderByAsc(SysMenu::getId))
                : sysMenuMapper.selectActiveMenusByUserId(user.getId());
        return MenuTreeConverter.buildMenuTree(menus);
    }

    private LoginLogVO toLoginLogVO(SysLoginLog entity) {
        LoginLogVO vo = new LoginLogVO();
        vo.setId(entity.getId());
        vo.setUserId(entity.getUserId());
        vo.setUsername(entity.getUsername());
        vo.setTime(entity.getCreateTime());
        vo.setIp(entity.getClientIp());
        vo.setLocation(resolveLocation(entity.getClientIp()));
        vo.setBrowser(entity.getUserAgent());
        vo.setStatusCode(entity.getStatus());
        vo.setStatus(Integer.valueOf(1).equals(entity.getStatus()) ? "成功" : "失败");
        vo.setMessage(entity.getMessage());
        return vo;
    }

    private String resolveLocation(String ip) {
        if (!StringUtils.hasText(ip) || "127.0.0.1".equals(ip) || "0:0:0:0:0:0:0:1".equals(ip)) {
            return "本机/内网";
        }
        if (ip.startsWith("10.") || ip.startsWith("192.168.") || ip.startsWith("172.")) {
            return "院内局域网";
        }
        return "外部网络";
    }
}
