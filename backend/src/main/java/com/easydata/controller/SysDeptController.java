package com.easydata.controller;

import com.easydata.common.Result;
import com.easydata.dto.DeptExportDTO;
import com.easydata.dto.DeptSaveDTO;
import com.easydata.service.SysDeptImportExportService;
import com.easydata.service.SysDeptService;
import com.easydata.vo.DeptImportPreviewVO;
import com.easydata.vo.DeptImportResultVO;
import com.easydata.vo.DeptVO;
import com.easydata.vo.QuickSearchVO;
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
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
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
    private final SysDeptImportExportService sysDeptImportExportService;

    public SysDeptController(SysDeptService sysDeptService,
                             SysDeptImportExportService sysDeptImportExportService) {
        this.sysDeptService = sysDeptService;
        this.sysDeptImportExportService = sysDeptImportExportService;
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

    /**
     * 下载树状科室导入模板（含示例父子行、下拉校验与填写说明）
     *
     * @return Excel 模板字节流
     */
    @GetMapping("/import/template")
    @PreAuthorize("@perm.has('system:dept:import')")
    public ResponseEntity<byte[]> downloadImportTemplate() {
        byte[] content = sysDeptImportExportService.buildImportTemplate();
        return buildExcelResponse(content, "科室导入模板.xlsx");
    }

    /**
     * 导出树状科室 Excel（DFS 前序 + 单元格缩进，可原样回导）
     *
     * @param dto 可选筛选参数
     * @return Excel 字节流
     */
    @PostMapping("/export")
    @PreAuthorize("@perm.has('system:dept:export')")
    public ResponseEntity<byte[]> exportDepts(@RequestBody(required = false) DeptExportDTO dto) {
        byte[] content = sysDeptImportExportService.exportDeptsExcel(dto);
        String rawName = (dto != null && StringUtils.hasText(dto.getFilename()))
                ? dto.getFilename().trim() : "组织架构科室";
        String filename = rawName.endsWith(".xlsx") ? rawName : rawName + ".xlsx";
        return buildExcelResponse(content, filename);
    }

    /**
     * 树状科室导入预校验（行级校验 + 跨库建图 + 环检测）
     *
     * @param file 上传的 .xlsx 文件
     * @param mode 导入策略：UPSERT / INSERT_ONLY
     * @return 预校验汇总与逐行明细
     */
    @PostMapping(value = "/import/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@perm.has('system:dept:import')")
    public Result<DeptImportPreviewVO> previewImport(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "mode", defaultValue = "UPSERT") String mode) {
        return Result.success(sysDeptImportExportService.previewImport(file, mode));
    }

    /**
     * 原子事务提交树状科室导入
     *
     * @param file 上传的 .xlsx 文件
     * @param mode 导入策略：UPSERT / INSERT_ONLY
     * @return 实际导入统计结果
     */
    @PostMapping(value = "/import/commit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@perm.has('system:dept:import')")
    public Result<DeptImportResultVO> commitImport(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "mode", defaultValue = "UPSERT") String mode) {
        return Result.success(sysDeptImportExportService.commitImport(file, mode));
    }

    private ResponseEntity<byte[]> buildExcelResponse(byte[] content, String filename) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(filename, StandardCharsets.UTF_8)
                .build());
        return ResponseEntity.ok().headers(headers).body(content);
    }
}
