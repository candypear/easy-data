package com.easydata.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.dto.ChangePasswordDTO;
import com.easydata.dto.LoginDTO;
import com.easydata.dto.LogoutDTO;
import com.easydata.dto.RefreshTokenDTO;
import com.easydata.dto.UpdateProfileDTO;
import com.easydata.vo.AuthProfileVO;
import com.easydata.vo.LoginLogVO;
import com.easydata.vo.LoginVO;
import com.easydata.vo.MenuNodeVO;
import com.easydata.vo.TokenPairVO;
import com.easydata.vo.UserProfileVO;

import java.util.List;

/**
 * 认证与个人会话服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface AuthService {

    /**
     * 账号密码登录，签发双 Token 并写入登录日志
     *
     * @param dto 登录入参
     * @return 登录结果
     */
    LoginVO login(LoginDTO dto);

    /**
     * 轮换刷新双 Token（旧 Refresh Token 立即吊销）
     *
     * @param dto 刷新令牌入参
     * @return 新双 Token 对
     */
    TokenPairVO refresh(RefreshTokenDTO dto);

    /**
     * 退出当前会话（吊销会话并立即驱逐 Caffeine 缓存）
     *
     * @param dto 退出入参，可为空
     */
    void logout(LogoutDTO dto);

    /**
     * 获取当前登录用户信息与权限集合
     *
     * @return 个人档案与权限集合
     */
    AuthProfileVO getCurrentProfile();

    /**
     * 更新当前登录用户基础资料
     *
     * @param dto 资料更新入参
     * @return 更新后的用户信息
     */
    UserProfileVO updateCurrentProfile(UpdateProfileDTO dto);

    /**
     * 获取当前登录用户动态菜单树
     *
     * @return 菜单树列表
     */
    List<MenuNodeVO> getCurrentMenus();

    /**
     * 自助修改密码（递增 token_version 并吊销全部活跃会话）
     *
     * @param dto 修改密码入参
     */
    void changePassword(ChangePasswordDTO dto);

    /**
     * 分页查询本人登录日志
     *
     * @param page 分页参数
     * @return 本人登录日志分页结果
     */
    IPage<LoginLogVO> pageMyLoginLogs(Page<LoginLogVO> page);
}
