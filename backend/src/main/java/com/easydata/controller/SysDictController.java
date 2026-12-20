package com.easydata.controller;

import com.easydata.common.Result;
import com.easydata.dto.BatchIdsDTO;
import com.easydata.dto.DictItemSaveDTO;
import com.easydata.dto.DictTypeSaveDTO;
import com.easydata.dto.ValidationGroups;
import com.easydata.service.SysDictService;
import com.easydata.vo.DictItemVO;
import com.easydata.vo.DictTypeVO;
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
 * 数据字典管理与缓存接口
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/dicts")
public class SysDictController {

    private final SysDictService sysDictService;

    public SysDictController(SysDictService sysDictService) {
        this.sysDictService = sysDictService;
    }

    /**
     * 查询字典类型列表
     *
     * @param keyword 关键词，可为空
     * @return 字典类型列表
     */
    @GetMapping("/types")
    @PreAuthorize("@perm.has('system:dict:list')")
    public Result<List<DictTypeVO>> listTypes(
            @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.success(sysDictService.listDictTypes(keyword));
    }

    /**
     * 新增字典类型
     *
     * @param dto 新增入参
     * @return 新增后的字典类型视图
     */
    @PostMapping("/types")
    @PreAuthorize("@perm.has('system:dict:add')")
    public Result<DictTypeVO> saveType(@RequestBody @Validated(ValidationGroups.Create.class) DictTypeSaveDTO dto) {
        return Result.success(sysDictService.saveDictType(dto));
    }

    /**
     * 编辑字典类型
     *
     * @param id  字典类型ID
     * @param dto 编辑入参
     * @return 更新后的字典类型视图
     */
    @PutMapping("/types/{id}")
    @PreAuthorize("@perm.has('system:dict:edit')")
    public Result<DictTypeVO> updateType(@PathVariable Long id,
                                         @RequestBody @Validated(ValidationGroups.Update.class) DictTypeSaveDTO dto) {
        return Result.success(sysDictService.updateDictType(id, dto));
    }

    /**
     * 删除字典类型
     *
     * @param id 字典类型ID
     * @return 操作结果
     */
    @DeleteMapping("/types/{id}")
    @PreAuthorize("@perm.has('system:dict:delete')")
    public Result<Void> removeType(@PathVariable Long id) {
        sysDictService.removeDictType(id);
        return Result.success();
    }

    /**
     * 管理端查询字典项明细
     *
     * @param dictCode 字典编码，可为空
     * @param keyword  关键词，可为空
     * @param status   状态，可为空
     * @return 字典项列表
     */
    @GetMapping("/items")
    @PreAuthorize("@perm.has('system:dict:list')")
    public Result<List<DictItemVO>> listItems(
            @RequestParam(value = "dictCode", required = false) String dictCode,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) Integer status) {
        return Result.success(sysDictService.listDictItems(dictCode, keyword, status));
    }

    /**
     * 按字典编码读取启用字典项（带 Caffeine 缓存，供全站下拉与标签复用）
     *
     * @param code 字典编码
     * @return 启用字典项列表
     */
    @GetMapping("/items/by-code/{code}")
    public Result<List<DictItemVO>> listEnabledItemsByCode(@PathVariable String code) {
        return Result.success(sysDictService.listEnabledItemsByCode(code));
    }

    /**
     * 新增字典项
     *
     * @param dto 新增入参
     * @return 新增后的字典项视图
     */
    @PostMapping("/items")
    @PreAuthorize("@perm.has('system:dict:add')")
    public Result<DictItemVO> saveItem(@RequestBody @Validated(ValidationGroups.Create.class) DictItemSaveDTO dto) {
        return Result.success(sysDictService.saveDictItem(dto));
    }

    /**
     * 拖拽重排字典项顺序
     *
     * @param dto 有序字典项ID列表
     * @return 操作结果
     */
    @PutMapping("/items/reorder")
    @PreAuthorize("@perm.has('system:dict:edit')")
    public Result<Void> reorderItems(@RequestBody @Validated BatchIdsDTO dto) {
        sysDictService.reorderDictItems(dto.getIds());
        return Result.success();
    }

    /**
     * 编辑字典项
     *
     * @param id  字典项ID
     * @param dto 编辑入参
     * @return 更新后的字典项视图
     */
    @PutMapping("/items/{id}")
    @PreAuthorize("@perm.has('system:dict:edit')")
    public Result<DictItemVO> updateItem(@PathVariable Long id,
                                         @RequestBody @Validated(ValidationGroups.Update.class) DictItemSaveDTO dto) {
        return Result.success(sysDictService.updateDictItem(id, dto));
    }

    /**
     * 删除字典项
     *
     * @param id 字典项ID
     * @return 操作结果
     */
    @DeleteMapping("/items/{id}")
    @PreAuthorize("@perm.has('system:dict:delete')")
    public Result<Void> removeItem(@PathVariable Long id) {
        sysDictService.removeDictItem(id);
        return Result.success();
    }

    /**
     * 刷新字典 Caffeine 本地缓存
     *
     * @return 操作结果
     */
    @PostMapping("/cache/refresh")
    @PreAuthorize("@perm.has('system:dict:edit')")
    public Result<Void> refreshCache() {
        sysDictService.refreshCache();
        return Result.success();
    }
}
