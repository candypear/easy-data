package com.easydata.controller;

import com.easydata.common.Result;
import com.easydata.dto.TablePinDTO;
import com.easydata.service.DsMetadataService;
import com.easydata.vo.MetadataSyncVO;
import com.easydata.vo.TableColumnsVO;
import com.easydata.vo.TableMetaVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 分层懒加载元数据同步与检索接口
 *
 * @author wzq
 * @date 2026-12-20
 */
@RestController
@RequestMapping("/api/datasources/{id}/metadata")
public class DsMetadataController {

    private final DsMetadataService dsMetadataService;

    public DsMetadataController(DsMetadataService dsMetadataService) {
        this.dsMetadataService = dsMetadataService;
    }

    /**
     * 按数据源同步策略（LAZY_INDEX / ON_DEMAND / FULL）触发元数据同步
     *
     * @param id 数据源ID
     * @return 同步统计结果
     */
    @PostMapping("/sync")
    @PreAuthorize("@perm.has('datasource:source:sync')")
    public Result<MetadataSyncVO> syncMetadata(@PathVariable Long id) {
        return Result.success(dsMetadataService.syncMetadata(id));
    }

    /**
     * 获取当前数据源可见的 Schema / 命名空间列表
     *
     * @param id 数据源ID
     * @return Schema 名称列表
     */
    @GetMapping("/schemas")
    @PreAuthorize("@perm.hasAny('workbench:sql:access', 'datasource:source:list')")
    public Result<List<String>> listSchemas(@PathVariable Long id) {
        return Result.success(dsMetadataService.listSchemas(id));
    }

    /**
     * 分层拉取数据表清单（pinned / recent / search Top 50）
     *
     * @param id      数据源ID
     * @param mode    模式：pinned / recent / search
     * @param schema  可选 Schema
     * @param keyword 可选关键词
     * @param limit   条数上限（默认 50）
     * @return 表索引列表
     */
    @GetMapping("/tables")
    @PreAuthorize("@perm.hasAny('workbench:sql:access', 'datasource:source:list')")
    public Result<List<TableMetaVO>> listTables(
            @PathVariable Long id,
            @RequestParam(value = "mode", defaultValue = "pinned") String mode,
            @RequestParam(value = "schema", required = false) String schema,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "limit", defaultValue = "50") Integer limit) {
        return Result.success(dsMetadataService.listTables(id, mode, schema, keyword, limit));
    }

    /**
     * 单表或批量懒加载字段列表（未缓存时即时单表抓取并回填 ds_column_meta）
     *
     * @param id           数据源ID
     * @param tables       逗号分隔表名列表，如 Schema.T1,Schema.T2
     * @param forceRefresh 是否强制刷新缓存
     * @return 字段集合列表
     */
    @GetMapping("/columns")
    @PreAuthorize("@perm.hasAny('workbench:sql:access', 'datasource:source:list')")
    public Result<List<TableColumnsVO>> listColumns(
            @PathVariable Long id,
            @RequestParam("tables") String tables,
            @RequestParam(value = "forceRefresh", defaultValue = "false") Boolean forceRefresh) {
        return Result.success(dsMetadataService.listColumns(id, tables, forceRefresh));
    }

    /**
     * 新增常用/星标表
     *
     * @param id  数据源ID
     * @param dto 星标入参
     * @return 星标表视图
     */
    @PostMapping("/pins")
    @PreAuthorize("@perm.hasAny('workbench:sql:access', 'datasource:source:edit')")
    public Result<TableMetaVO> pinTable(@PathVariable Long id,
                                        @RequestBody @Validated TablePinDTO dto) {
        return Result.success(dsMetadataService.pinTable(id, dto));
    }

    /**
     * 取消常用/星标表
     *
     * @param id    数据源ID
     * @param pinId 星标ID
     * @return 操作结果
     */
    @DeleteMapping("/pins/{pinId}")
    @PreAuthorize("@perm.hasAny('workbench:sql:access', 'datasource:source:edit')")
    public Result<Void> unpinTable(@PathVariable Long id,
                                   @PathVariable Long pinId) {
        dsMetadataService.unpinTable(id, pinId);
        return Result.success();
    }
}
