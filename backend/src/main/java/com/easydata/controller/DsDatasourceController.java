package com.easydata.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.easydata.common.Result;
import com.easydata.dto.DatasourceGrantsSaveDTO;
import com.easydata.dto.DatasourceSaveDTO;
import com.easydata.dto.DatasourceTestDraftDTO;
import com.easydata.dto.ValidationGroups;
import com.easydata.service.DsDatasourceService;
import com.easydata.vo.DatasourceGrantVO;
import com.easydata.vo.DatasourceTestVO;
import com.easydata.vo.DatasourceVO;
import org.springframework.security.access.prepost.PreAuthorize;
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

import java.util.List;

/**
 * 数据源配置、连通测试与访问授权接口
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/datasources")
public class DsDatasourceController {

    private final DsDatasourceService dsDatasourceService;

    public DsDatasourceController(DsDatasourceService dsDatasourceService) {
        this.dsDatasourceService = dsDatasourceService;
    }

    /**
     * 分页查询数据源列表（密码字段永不返回）
     *
     * @param page    分页参数（current、size）
     * @param keyword 关键词，可为空
     * @param envTag  环境标签，可为空
     * @param dbType  方言类型，可为空
     * @param status  状态，可为空
     * @return 数据源分页结果
     */
    @GetMapping
    @PreAuthorize("@perm.has('datasource:source:list')")
    public Result<IPage<DatasourceVO>> pageDatasources(
            Page<DatasourceVO> page,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "envTag", required = false) String envTag,
            @RequestParam(value = "dbType", required = false) String dbType,
            @RequestParam(value = "status", required = false) Integer status) {
        return Result.success(dsDatasourceService.pageDatasources(page, keyword, envTag, dbType, status));
    }

    /**
     * 获取当前用户已授权可用的启用数据源列表
     *
     * @param scene 场景：request-提单选择 workbench-工作台连接
     * @return 可用数据源列表
     */
    @GetMapping("/available")
    public Result<List<DatasourceVO>> listAvailable(
            @RequestParam(value = "scene", defaultValue = "request") String scene) {
        return Result.success(dsDatasourceService.listAvailableDatasources(scene));
    }

    /**
     * 查询数据源详情（密码永不回显）
     *
     * @param id 数据源ID
     * @return 数据源视图
     */
    @GetMapping("/{id}")
    @PreAuthorize("@perm.has('datasource:source:list')")
    public Result<DatasourceVO> getDatasource(@PathVariable Long id) {
        return Result.success(dsDatasourceService.getDatasourceDetail(id));
    }

    /**
     * 新增数据源（密码 AES-256-GCM 加密存储）
     *
     * @param dto 新增入参
     * @return 新增后的数据源视图
     */
    @PostMapping
    @PreAuthorize("@perm.has('datasource:source:add')")
    public Result<DatasourceVO> saveDatasource(@RequestBody @Validated(ValidationGroups.Create.class) DatasourceSaveDTO dto) {
        return Result.success(dsDatasourceService.saveDatasource(dto));
    }

    /**
     * 编辑数据源（密码留空不覆盖，自动重建连接池）
     *
     * @param id  数据源ID
     * @param dto 编辑入参
     * @return 更新后的数据源视图
     */
    @PutMapping("/{id}")
    @PreAuthorize("@perm.has('datasource:source:edit')")
    public Result<DatasourceVO> updateDatasource(@PathVariable Long id,
                                                 @RequestBody @Validated(ValidationGroups.Update.class) DatasourceSaveDTO dto) {
        return Result.success(dsDatasourceService.updateDatasource(id, dto));
    }

    /**
     * 删除数据源并关闭连接池
     *
     * @param id 数据源ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.has('datasource:source:delete')")
    public Result<Void> removeDatasource(@PathVariable Long id) {
        dsDatasourceService.removeDatasource(id);
        return Result.success();
    }

    /**
     * 测试已保存数据源的连通性
     *
     * @param id 数据源ID
     * @return 测试结果
     */
    @PostMapping("/{id}/test")
    @PreAuthorize("@perm.has('datasource:source:test')")
    public Result<DatasourceTestVO> testSaved(@PathVariable Long id) {
        return Result.success(dsDatasourceService.testSavedDatasource(id));
    }

    /**
     * 保存前用表单参数实时测试连通性
     *
     * @param dto 表单参数
     * @return 测试结果
     */
    @PostMapping("/test-draft")
    @PreAuthorize("@perm.has('datasource:source:test')")
    public Result<DatasourceTestVO> testDraft(@RequestBody @Validated DatasourceTestDraftDTO dto) {
        return Result.success(dsDatasourceService.testDraftDatasource(dto));
    }

    /**
     * 查询数据源授权配置列表
     *
     * @param id 数据源ID
     * @return 授权列表
     */
    @GetMapping("/{id}/grants")
    @PreAuthorize("@perm.has('datasource:source:grant')")
    public Result<List<DatasourceGrantVO>> listGrants(@PathVariable Long id) {
        return Result.success(dsDatasourceService.listGrants(id));
    }

    /**
     * 覆盖保存数据源授权配置
     *
     * @param id  数据源ID
     * @param dto 授权入参
     * @return 保存后的授权列表
     */
    @PutMapping("/{id}/grants")
    @PreAuthorize("@perm.has('datasource:source:grant')")
    public Result<List<DatasourceGrantVO>> saveGrants(@PathVariable Long id,
                                                      @RequestBody DatasourceGrantsSaveDTO dto) {
        return Result.success(dsDatasourceService.saveGrants(id, dto));
    }
}
