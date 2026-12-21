package com.easydata.service;

import com.easydata.dto.DeptExportDTO;
import com.easydata.vo.DeptImportPreviewVO;
import com.easydata.vo.DeptImportResultVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 树状科室导入导出服务接口
 *
 * @author wzq
 * @date 2026-12-21
 */
public interface SysDeptImportExportService {

    /**
     * 生成带示例父子结构、下拉校验与填写说明的 .xlsx 导入模板
     *
     * @return Excel 字节数组
     */
    byte[] buildImportTemplate();

    /**
     * 按 DFS 前序与排序导出带视觉缩进的树状科室 .xlsx
     *
     * @param dto 可选筛选条件（默认保留祖先防孤儿）
     * @return Excel 字节数组
     */
    byte[] exportDeptsExcel(DeptExportDTO dto);

    /**
     * 预校验导入 Excel（行级校验 + 跨库建图 + 拓扑环检测）
     *
     * @param file Excel 文件（.xlsx）
     * @param mode 导入策略：UPSERT / INSERT_ONLY
     * @return 逐行预校验预览结果
     */
    DeptImportPreviewVO previewImport(MultipartFile file, String mode);

    /**
     * 原子事务提交树状科室导入（任何行存在错误则整批拒绝，不落库）
     *
     * @param file Excel 文件（.xlsx）
     * @param mode 导入策略：UPSERT / INSERT_ONLY
     * @return 导入统计结果
     */
    DeptImportResultVO commitImport(MultipartFile file, String mode);
}
