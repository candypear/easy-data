package com.easydata.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.common.Result;
import com.easydata.dto.ChangePasswordDTO;
import com.easydata.dto.LoginDTO;
import com.easydata.dto.LogoutDTO;
import com.easydata.dto.RefreshTokenDTO;
import com.easydata.dto.UpdateProfileDTO;
import com.easydata.service.AuthService;
import com.easydata.vo.AuthProfileVO;
import com.easydata.vo.LoginLogVO;
import com.easydata.vo.LoginVO;
import com.easydata.vo.MenuNodeVO;
import com.easydata.vo.TokenPairVO;
import com.easydata.vo.UserProfileVO;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 认证与个人会话接口
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * 账号密码登录并签发双 Token
     *
     * @param dto 登录入参
     * @return 双 Token、用户信息、权限与菜单树
     */
    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody @Validated LoginDTO dto) {
        return Result.success(authService.login(dto));
    }

    /**
     * 使用 Refresh Token 轮换刷新双 Token
     *
     * @param dto 刷新令牌入参
     * @return 新双 Token 对
     */
    @PostMapping("/refresh")
    public Result<TokenPairVO> refresh(@RequestBody @Validated RefreshTokenDTO dto) {
        return Result.success(authService.refresh(dto));
    }

    /**
     * 退出当前会话并吊销令牌
     *
     * @param dto 可选刷新令牌入参
     * @return 操作结果
     */
    @PostMapping("/logout")
    public Result<Void> logout(@RequestBody(required = false) LogoutDTO dto) {
        authService.logout(dto);
        return Result.success();
    }

    /**
     * 获取当前登录用户信息与权限集合
     *
     * @return 个人档案与权限列表
     */
    @GetMapping("/profile")
    public Result<AuthProfileVO> getProfile() {
        return Result.success(authService.getCurrentProfile());
    }

    /**
     * 更新当前登录用户基础资料
     *
     * @param dto 资料更新入参
     * @return 更新后的用户信息
     */
    @PutMapping("/profile")
    public Result<UserProfileVO> updateProfile(@RequestBody @Validated UpdateProfileDTO dto) {
        return Result.success(authService.updateCurrentProfile(dto));
    }

    /**
     * 获取当前登录用户动态菜单树
     *
     * @return 菜单树
     */
    @GetMapping("/menus")
    public Result<List<MenuNodeVO>> listMenus() {
        return Result.success(authService.getCurrentMenus());
    }

    /**
     * 自助修改密码（成功后递增 token_version 强制重登）
     *
     * @param dto 修改密码入参
     * @return 操作结果
     */
    @PutMapping("/password")
    public Result<Void> updatePassword(@RequestBody @Validated ChangePasswordDTO dto) {
        authService.changePassword(dto);
        return Result.success();
    }

    /**
     * 分页查看本人登录日志
     *
     * @param page 分页参数（current、size）
     * @return 本人登录日志分页结果
     */
    @GetMapping("/login-logs")
    public Result<IPage<LoginLogVO>> pageLoginLogs(Page<LoginLogVO> page) {
        return Result.success(authService.pageMyLoginLogs(page));
    }
}
