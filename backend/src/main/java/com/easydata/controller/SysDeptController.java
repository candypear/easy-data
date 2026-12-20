package com.easydata.controller;

import com.easydata.common.Result;
import com.easydata.dto.DeptSaveDTO;
import com.easydata.service.SysDeptService;
import com.easydata.vo.DeptVO;
import com.easydata.vo.QuickSearchVO;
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
 * 科室/组织架构管理接口
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/depts")
public class SysDeptController {

    private final SysDeptService sysDeptService;

    public SysDeptController(SysDeptService sysDeptService) {
        this.sysDeptService = sysDeptService;
    }

    /**
     * 获取全量科室列表（已登录用户均可读取供下拉选择器使用）
     *
     * @return 科室视图列表
     */
    @GetMapping
    public Result<List<DeptVO>> listDepts() {
        return Result.success(sysDeptService.listAllDepts());
    }

    /**
     * Ctrl+K 快捷检索科室
     *
     * @param keyword 关键词，可为空
     * @return 快捷检索结果
     */
    @GetMapping("/quick-search")
    public Result<List<QuickSearchVO>> quickSearch(
            @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.success(sysDeptService.quickSearch(keyword));
    }

    /**
     * 新增科室
     *
     * @param dto 新增入参
     * @return 新增后的科室视图
     */
    @PostMapping
    @PreAuthorize("@perm.has('system:dept:add')")
    public Result<DeptVO> saveDept(@RequestBody @Validated DeptSaveDTO dto) {
        return Result.success(sysDeptService.saveDept(dto));
    }

    /**
     * 编辑科室
     *
     * @param id  科室ID
     * @param dto 编辑入参
     * @return 更新后的科室视图
     */
    @PutMapping("/{id}")
    @PreAuthorize("@perm.has('system:dept:edit')")
    public Result<DeptVO> updateDept(@PathVariable Long id,
                                     @RequestBody @Validated DeptSaveDTO dto) {
        return Result.success(sysDeptService.updateDept(id, dto));
    }

    /**
     * 删除科室（存在子科室或人员时阻断）
     *
     * @param id 科室ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.has('system:dept:delete')")
    public Result<Void> removeDept(@PathVariable Long id) {
        sysDeptService.removeDept(id);
        return Result.success();
    }
}
