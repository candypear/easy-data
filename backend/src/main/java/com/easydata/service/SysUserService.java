package com.easydata.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.easydata.dto.UserBatchRolesDTO;
import com.easydata.dto.UserExportDTO;
import com.easydata.dto.UserImportDTO;
import com.easydata.dto.UserSaveDTO;
import com.easydata.entity.SysUser;
import com.easydata.vo.QuickSearchVO;
import com.easydata.vo.UserImportProgressVO;
import com.easydata.vo.UserVO;

import java.util.List;

/**
 * 用户管理服务接口
 *
 * @author wzq
 * @date 2026-12-20
 */
public interface SysUserService extends IService<SysUser> {

    /**
     * 分页查询用户列表（支持科室含下级、关键词、状态筛选）
     *
     * @param page    分页参数
     * @param deptId  科室ID，可为空
     * @param keyword 姓名/账号/手机号关键词，可为空
     * @param status  状态，可为空
     * @return 用户分页结果
     */
    IPage<UserVO> pageUsers(Page<UserVO> page, Long deptId, String keyword, Integer status);

    /**
     * 查询单个用户详情
     *
     * @param id 用户ID
     * @return 用户视图对象
     */
    UserVO getUserDetail(Long id);

    /**
     * 新增用户并绑定角色
     *
     * @param dto 新增入参
     * @return 新增后的用户视图
     */
    UserVO saveUser(UserSaveDTO dto);

    /**
     * 编辑用户（停用时递增 token_version 并吊销全部活跃会话）
     *
     * @param id  用户ID
     * @param dto 编辑入参
     * @return 更新后的用户视图
     */
    UserVO updateUser(Long id, UserSaveDTO dto);

    /**
     * 管理员重置用户密码（同时递增 token_version 并吊销全部会话）
     *
     * @param id          用户ID
     * @param newPassword 新密码，为空时使用默认密码
     */
    void resetPassword(Long id, String newPassword);

    /**
     * 逻辑删除单个用户（禁止删除内置超管）
     *
     * @param id 用户ID
     */
    void removeUser(Long id);

    /**
     * 批量逻辑删除用户（禁止删除内置超管）
     *
     * @param ids 用户ID列表
     */
    void removeUsersBatch(List<Long> ids);

    /**
     * 为单个用户覆盖分配角色
     *
     * @param userId  用户ID
     * @param roleIds 角色ID列表
     */
    void assignUserRoles(Long userId, List<Long> roleIds);

    /**
     * 批量为用户分配角色（支持 append / replace）
     *
     * @param dto 批量分配入参
     */
    void batchAssignRoles(UserBatchRolesDTO dto);

    /**
     * 导出用户列表为 Excel (.xlsx) 字节数组
     *
     * @param dto 导出配置与筛选条件
     * @return xlsx 二进制内容
     */
    byte[] exportUsersExcel(UserExportDTO dto);

    /**
     * 提交用户批量导入任务并返回任务ID
     *
     * @param dto 导入行与重复策略
     * @return 导入任务ID
     */
    String submitImportTask(UserImportDTO dto);

    /**
     * 查询导入任务进度
     *
     * @param taskId 任务ID
     * @return 进度视图
     */
    UserImportProgressVO getImportProgress(String taskId);

    /**
     * Ctrl+K 快捷检索用户
     *
     * @param keyword 关键词
     * @return 匹配结果列表
     */
    List<QuickSearchVO> quickSearch(String keyword);

    /**
     * 批量将用户实体装配为 UserVO（含科室名与角色信息）
     *
     * @param users 用户实体列表
     * @return UserVO 列表
     */
    List<UserVO> assembleUserVOs(List<SysUser> users);
}
