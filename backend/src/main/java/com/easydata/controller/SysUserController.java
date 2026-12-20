package com.easydata.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.common.Result;
import com.easydata.dto.BatchIdsDTO;
import com.easydata.dto.UserBatchRolesDTO;
import com.easydata.dto.UserExportDTO;
import com.easydata.dto.UserImportDTO;
import com.easydata.dto.UserResetPasswordDTO;
import com.easydata.dto.UserRoleAssignDTO;
import com.easydata.dto.UserSaveDTO;
import com.easydata.dto.ValidationGroups;
import com.easydata.service.SysUserService;
import com.easydata.vo.QuickSearchVO;
import com.easydata.vo.UserImportProgressVO;
import com.easydata.vo.UserVO;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 用户管理接口
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/users")
public class SysUserController {

    private final SysUserService sysUserService;

    public SysUserController(SysUserService sysUserService) {
        this.sysUserService = sysUserService;
    }

    /**
     * 分页查询用户列表
     *
     * @param page    分页参数（current、size）
     * @param deptId  所属科室ID，可为空
     * @param keyword 关键词，可为空
     * @param status  状态，可为空
     * @return 用户分页结果
     */
    @GetMapping
    @PreAuthorize("@perm.has('system:user:list')")
    public Result<IPage<UserVO>> pageUsers(
            Page<UserVO> page,
            @RequestParam(value = "deptId", required = false) Long deptId,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) Integer status) {
        return Result.success(sysUserService.pageUsers(page, deptId, keyword, status));
    }

    /**
     * Ctrl+K 快捷检索用户（任意已登录用户可用，也供选人下拉使用）
     *
     * @param keyword 关键词，可为空
     * @return 快捷检索结果
     */
    @GetMapping("/quick-search")
    public Result<List<QuickSearchVO>> quickSearch(
            @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.success(sysUserService.quickSearch(keyword));
    }

    /**
     * 获取全量启用用户选项列表（供选人组件与审批流设计器使用）
     *
     * @param deptId  可选科室ID
     * @param keyword 可选关键词
     * @return 用户列表
     */
    @GetMapping("/options")
    public Result<List<UserVO>> listUserOptions(
            @RequestParam(value = "deptId", required = false) Long deptId,
            @RequestParam(value = "keyword", required = false) String keyword) {
        Page<UserVO> page = new Page<>(1, 500);
        return Result.success(sysUserService.pageUsers(page, deptId, keyword, 1).getRecords());
    }

    /**
     * 查询单个用户详情
     *
     * @param id 用户ID
     * @return 用户视图
     */
    @GetMapping("/{id}")
    @PreAuthorize("@perm.has('system:user:list')")
    public Result<UserVO> getUser(@PathVariable Long id) {
        return Result.success(sysUserService.getUserDetail(id));
    }

    /**
     * 新增用户
     *
     * @param dto 新增入参
     * @return 新增后的用户视图
     */
    @PostMapping
    @PreAuthorize("@perm.has('system:user:add')")
    public Result<UserVO> saveUser(@RequestBody @Validated(ValidationGroups.Create.class) UserSaveDTO dto) {
        return Result.success(sysUserService.saveUser(dto));
    }

    /**
     * 编辑用户（停用时自动递增 token_version 强制下线）
     *
     * @param id  用户ID
     * @param dto 编辑入参
     * @return 更新后的用户视图
     */
    @PutMapping("/{id}")
    @PreAuthorize("@perm.has('system:user:edit')")
    public Result<UserVO> updateUser(@PathVariable Long id,
                                     @RequestBody @Validated(ValidationGroups.Update.class) UserSaveDTO dto) {
        return Result.success(sysUserService.updateUser(id, dto));
    }

    /**
     * 管理员重置用户密码（同时递增 token_version）
     *
     * @param id  用户ID
     * @param dto 重置密码入参，可为空
     * @return 操作结果
     */
    @PutMapping("/{id}/reset-password")
    @PreAuthorize("@perm.has('system:user:edit')")
    public Result<Void> resetPassword(@PathVariable Long id,
                                      @RequestBody(required = false) @Validated UserResetPasswordDTO dto) {
        sysUserService.resetPassword(id, dto == null ? null : dto.getPassword());
        return Result.success();
    }

    /**
     * 删除单个用户
     *
     * @param id 用户ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.has('system:user:delete')")
    public Result<Void> removeUser(@PathVariable Long id) {
        sysUserService.removeUser(id);
        return Result.success();
    }

    /**
     * 批量删除用户
     *
     * @param dto ID列表入参
     * @return 操作结果
     */
    @DeleteMapping("/batch")
    @PreAuthorize("@perm.has('system:user:delete')")
    public Result<Void> removeUsersBatch(@RequestBody @Validated BatchIdsDTO dto) {
        sysUserService.removeUsersBatch(dto.getIds());
        return Result.success();
    }

    /**
     * 分配单个用户角色
     *
     * @param id  用户ID
     * @param dto 角色ID列表入参
     * @return 操作结果
     */
    @PutMapping("/{id}/roles")
    @PreAuthorize("@perm.has('system:user:edit')")
    public Result<Void> assignRoles(@PathVariable Long id,
                                    @RequestBody @Validated UserRoleAssignDTO dto) {
        sysUserService.assignUserRoles(id, dto.getRoleIds());
        return Result.success();
    }

    /**
     * 批量分配角色
     *
     * @param dto 批量角色入参
     * @return 操作结果
     */
    @PostMapping("/batch-roles")
    @PreAuthorize("@perm.has('system:user:edit')")
    public Result<Void> batchAssignRoles(@RequestBody @Validated UserBatchRolesDTO dto) {
        sysUserService.batchAssignRoles(dto);
        return Result.success();
    }

    /**
     * 导出用户 Excel 二进制流
     *
     * @param dto 导出配置与筛选条件
     * @return Excel 文件响应流
     */
    @PostMapping("/export")
    @PreAuthorize("@perm.has('system:user:export')")
    public ResponseEntity<byte[]> exportUsers(@RequestBody(required = false) UserExportDTO dto) {
        byte[] content = sysUserService.exportUsersExcel(dto);
        String rawName = (dto != null && StringUtils.hasText(dto.getFilename()))
                ? dto.getFilename().trim() : "用户列表";
        String filename = rawName.endsWith(".xlsx") ? rawName : rawName + ".xlsx";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(filename, StandardCharsets.UTF_8)
                .build());
        return ResponseEntity.ok().headers(headers).body(content);
    }

    /**
     * 提交用户批量导入任务
     *
     * @param dto 导入行数据
     * @return 包含 taskId 的结果
     */
    @PostMapping("/import")
    @PreAuthorize("@perm.has('system:user:import')")
    public Result<Map<String, String>> importUsers(@RequestBody @Validated UserImportDTO dto) {
        String taskId = sysUserService.submitImportTask(dto);
        return Result.success(Map.of("taskId", taskId));
    }

    /**
     * 轮询用户批量导入任务进度
     *
     * @param taskId 任务ID
     * @return 导入进度视图
     */
    @GetMapping("/import/{taskId}")
    @PreAuthorize("@perm.has('system:user:import')")
    public Result<UserImportProgressVO> getImportProgress(@PathVariable String taskId) {
        return Result.success(sysUserService.getImportProgress(taskId));
    }
}
