package com.easydata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.easydata.common.ResultCode;
import com.easydata.dto.DeptExportDTO;
import com.easydata.entity.SysDept;
import com.easydata.entity.SysUser;
import com.easydata.exception.BusinessException;
import com.easydata.mapper.SysDeptMapper;
import com.easydata.mapper.SysUserMapper;
import com.easydata.service.SysAuditLogService;
import com.easydata.service.SysDeptImportExportService;
import com.easydata.vo.DeptImportPreviewVO;
import com.easydata.vo.DeptImportResultVO;
import com.easydata.vo.DeptImportRowVO;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.DataValidationConstraint;
import org.apache.poi.ss.usermodel.DataValidationHelper;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 树状科室 Excel 导入导出服务实现
 *
 * @author wzq
 * @date 2026-12-21
 */
@Service
public class SysDeptImportExportServiceImpl implements SysDeptImportExportService {

    public static final String MODE_UPSERT = "UPSERT";
    public static final String MODE_INSERT_ONLY = "INSERT_ONLY";

    private static final long MAX_EXCEL_BYTES = 5L * 1024 * 1024;
    private static final int MAX_IMPORT_ROWS = 2000;

    private static final String[] TEMPLATE_HEADERS = {
            "层级", "科室编码*", "科室名称*", "上级科室编码", "上级科室名称",
            "完整路径", "科室类型", "负责人账号", "负责人姓名", "联系电话",
            "排序", "状态", "备注"
    };

    private static final String[] EXPORT_HEADERS = {
            "层级", "科室编码*", "科室名称*", "上级科室编码", "上级科室名称",
            "完整路径", "科室类型", "负责人账号", "负责人姓名", "联系电话",
            "排序", "状态", "备注", "成员数(含下级)"
    };

    private static final int[] COLUMN_WIDTHS = {
            8, 18, 28, 18, 20,
            34, 14, 16, 14, 16,
            8, 10, 26, 16
    };

    private static final String[] DEPT_TYPE_LABELS = {
            "医院总部", "中心部门", "临床科室", "医技科室", "行政职能"
    };

    private static final Map<String, String> DEPT_TYPE_CODE_TO_LABEL = new LinkedHashMap<>();
    private static final Map<String, String> DEPT_TYPE_INPUT_TO_CODE = new HashMap<>();

    static {
        DEPT_TYPE_CODE_TO_LABEL.put("HOSPITAL", "医院总部");
        DEPT_TYPE_CODE_TO_LABEL.put("CENTER", "中心部门");
        DEPT_TYPE_CODE_TO_LABEL.put("CLINICAL", "临床科室");
        DEPT_TYPE_CODE_TO_LABEL.put("TECH", "医技科室");
        DEPT_TYPE_CODE_TO_LABEL.put("ADMIN", "行政职能");
        for (Map.Entry<String, String> entry : DEPT_TYPE_CODE_TO_LABEL.entrySet()) {
            DEPT_TYPE_INPUT_TO_CODE.put(entry.getKey().toUpperCase(Locale.ROOT), entry.getKey());
            DEPT_TYPE_INPUT_TO_CODE.put(entry.getValue(), entry.getKey());
        }
    }

    private final SysDeptMapper sysDeptMapper;
    private final SysUserMapper sysUserMapper;
    private final SysAuditLogService sysAuditLogService;

    public SysDeptImportExportServiceImpl(SysDeptMapper sysDeptMapper,
                                          SysUserMapper sysUserMapper,
                                          SysAuditLogService sysAuditLogService) {
        this.sysDeptMapper = sysDeptMapper;
        this.sysUserMapper = sysUserMapper;
        this.sysAuditLogService = sysAuditLogService;
    }

    @Override
    public byte[] buildImportTemplate() {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("科室导入模板");
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle bodyStyle = createBodyStyle(workbook, 0);

            writeHeaderRow(sheet, TEMPLATE_HEADERS, headerStyle);

            Object[][] samples = {
                    {1, "EXAMPLE_HQ", "示例总院", "", "", "示例总院", "医院总部", "admin", "陈明远", "021-88001000", 1, "启用", "根节点示例（上级编码留空）"},
                    {2, "EXAMPLE_CLINIC", "示例临床中心", "EXAMPLE_HQ", "示例总院", "示例总院/示例临床中心", "中心部门", "", "", "021-88001010", 1, "启用", "二级中心示例"},
                    {3, "EXAMPLE_CARDIO", "示例心内科", "EXAMPLE_CLINIC", "示例临床中心", "示例总院/示例临床中心/示例心内科", "临床科室", "", "", "021-88001011", 1, "启用", "三级科室示例，导入前请替换为真实数据"}
            };

            Map<Integer, CellStyle> indentStyles = new HashMap<>();
            for (int i = 0; i < samples.length; i++) {
                Row row = sheet.createRow(i + 1);
                Object[] values = samples[i];
                int level = (Integer) values[0];
                for (int c = 0; c < values.length; c++) {
                    Cell cell = row.createCell(c);
                    Object v = values[c];
                    if (v instanceof Number n) {
                        cell.setCellValue(n.intValue());
                    } else {
                        cell.setCellValue(String.valueOf(v));
                    }
                    if (c == 2) {
                        cell.setCellStyle(indentStyles.computeIfAbsent(level - 1,
                                ind -> createBodyStyle(workbook, ind)));
                    } else {
                        cell.setCellStyle(bodyStyle);
                    }
                }
            }

            applySheetDecorations(sheet, TEMPLATE_HEADERS.length, 2000);
            addGuideSheet(workbook);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "生成科室导入模板失败");
        }
    }

    @Override
    public byte[] exportDeptsExcel(DeptExportDTO dto) {
        List<SysDept> allDepts = sysDeptMapper.selectList(new LambdaQueryWrapper<SysDept>()
                .orderByAsc(SysDept::getSortNo)
                .orderByAsc(SysDept::getId));
        List<SysUser> allUsers = sysUserMapper.selectList(null);

        Map<Long, SysUser> userById = new HashMap<>();
        Map<Long, Integer> directCountMap = new HashMap<>();
        for (SysUser u : allUsers) {
            userById.put(u.getId(), u);
            if (u.getDeptId() != null) {
                directCountMap.merge(u.getDeptId(), 1, Integer::sum);
            }
        }
        Map<Long, SysDept> deptById = new HashMap<>();
        Map<Long, List<SysDept>> childrenMap = new HashMap<>();
        for (SysDept d : allDepts) {
            deptById.put(d.getId(), d);
            long pid = d.getParentId() == null ? 0L : d.getParentId();
            childrenMap.computeIfAbsent(pid, k -> new ArrayList<>()).add(d);
        }

        // 计算含下级成员数
        Map<Long, Integer> totalCountMap = new HashMap<>();
        for (SysDept d : allDepts) {
            int direct = directCountMap.getOrDefault(d.getId(), 0);
            totalCountMap.merge(d.getId(), direct, Integer::sum);
            if (StringUtils.hasText(d.getAncestors())) {
                for (String seg : d.getAncestors().split(",")) {
                    try {
                        long ancId = Long.parseLong(seg.trim());
                        if (ancId > 0L) {
                            totalCountMap.merge(ancId, direct, Integer::sum);
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }

        // 筛选时默认保留祖先节点以防导出孤儿行
        Set<Long> visibleIds = computeVisibleIds(allDepts, deptById, userById, dto);
        List<ExportFlatNode> ordered = new ArrayList<>();
        flattenDfs(0L, 1, "", childrenMap, visibleIds, ordered);

        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("组织架构");
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle bodyStyle = createBodyStyle(workbook, 0);
            Map<Integer, CellStyle> indentStyles = new HashMap<>();

            writeHeaderRow(sheet, EXPORT_HEADERS, headerStyle);

            for (int i = 0; i < ordered.size(); i++) {
                ExportFlatNode node = ordered.get(i);
                SysDept d = node.dept;
                SysDept parent = (d.getParentId() != null && d.getParentId() > 0L)
                        ? deptById.get(d.getParentId()) : null;
                SysUser leader = d.getLeaderId() == null ? null : userById.get(d.getLeaderId());

                Row row = sheet.createRow(i + 1);
                Object[] values = {
                        node.level,
                        nullToEmpty(d.getCode()),
                        nullToEmpty(d.getName()),
                        parent == null ? "" : nullToEmpty(parent.getCode()),
                        parent == null ? "" : nullToEmpty(parent.getName()),
                        node.fullPath,
                        DEPT_TYPE_CODE_TO_LABEL.getOrDefault(d.getDeptType(), nullToEmpty(d.getDeptType())),
                        leader == null ? "" : nullToEmpty(leader.getUsername()),
                        leader == null ? "" : nullToEmpty(leader.getRealName()),
                        nullToEmpty(d.getPhone()),
                        d.getSortNo() == null ? 0 : d.getSortNo(),
                        Integer.valueOf(0).equals(d.getStatus()) ? "停用" : "启用",
                        nullToEmpty(d.getRemark()),
                        totalCountMap.getOrDefault(d.getId(), 0)
                };

                int indent = Math.max(0, Math.min(node.level - 1, 15));
                for (int c = 0; c < values.length; c++) {
                    Cell cell = row.createCell(c);
                    Object v = values[c];
                    if (v instanceof Number n) {
                        cell.setCellValue(n.intValue());
                    } else {
                        cell.setCellValue(String.valueOf(v));
                    }
                    if (c == 2) {
                        cell.setCellStyle(indentStyles.computeIfAbsent(indent,
                                ind -> createBodyStyle(workbook, ind)));
                    } else {
                        cell.setCellStyle(bodyStyle);
                    }
                }
            }

            applySheetDecorations(sheet, EXPORT_HEADERS.length, Math.max(ordered.size() + 200, 500));
            workbook.write(out);

            sysAuditLogService.record("DEPT", "EXPORT", "DEPT", "excel",
                    Map.of("rowCount", ordered.size()), "SUCCESS", null);
            return out.toByteArray();
        } catch (IOException e) {
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "导出科室 Excel 失败");
        }
    }

    @Override
    public DeptImportPreviewVO previewImport(MultipartFile file, String mode) {
        return analyzeImport(file, normalizeMode(mode)).preview;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DeptImportResultVO commitImport(MultipartFile file, String mode) {
        String normalizedMode = normalizeMode(mode);
        ImportAnalysis analysis = analyzeImport(file, normalizedMode);
        if (analysis.preview.getErrorCount() > 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR,
                    "导入数据存在 " + analysis.preview.getErrorCount() + " 行错误，整批已取消（未修改任何数据）");
        }

        List<ParsedImportRow> activeRows = analysis.activeRows;
        if (activeRows.isEmpty()) {
            DeptImportResultVO empty = new DeptImportResultVO();
            empty.setCreatedCount(0);
            empty.setUpdatedCount(0);
            empty.setMovedCount(0);
            empty.setSkippedCount(analysis.preview.getSkipCount());
            empty.setTotalProcessed(0);
            return empty;
        }

        // 按候选图深度排序（保证父节点先于子节点落库）
        Map<String, Integer> depthCache = new HashMap<>();
        activeRows.sort(Comparator
                .comparingInt((ParsedImportRow r) -> computeDepth(r.vo.getCode(), analysis.candidateParentByCode, depthCache))
                .thenComparingInt(r -> r.vo.getRowNum()));

        Map<String, Long> codeToId = new HashMap<>();
        Map<Long, String> idToAncestors = new HashMap<>();
        for (SysDept d : analysis.dbDepts) {
            codeToId.put(d.getCode(), d.getId());
            idToAncestors.put(d.getId(), StringUtils.hasText(d.getAncestors()) ? d.getAncestors() : "0");
        }

        int created = 0;
        int updated = 0;
        int moved = 0;

        for (ParsedImportRow item : activeRows) {
            DeptImportRowVO vo = item.vo;
            Long parentId = 0L;
            String ancestors = "0";
            if (StringUtils.hasText(vo.getParentCode())) {
                parentId = codeToId.get(vo.getParentCode());
                if (parentId == null) {
                    throw new BusinessException(ResultCode.PARAM_ERROR,
                            "第 " + vo.getRowNum() + " 行上级科室编码解析失败：" + vo.getParentCode());
                }
                ancestors = idToAncestors.getOrDefault(parentId, "0") + "," + parentId;
            }

            SysDept existing = analysis.dbByCode.get(vo.getCode());
            if (existing == null) {
                SysDept dept = new SysDept();
                dept.setParentId(parentId);
                dept.setAncestors(ancestors);
                dept.setCode(vo.getCode());
                dept.setName(vo.getName());
                dept.setDeptType(vo.getDeptType());
                dept.setLeaderId(item.leaderId);
                dept.setPhone(vo.getPhone());
                dept.setSortNo(vo.getSort());
                dept.setStatus(vo.getStatus());
                dept.setRemark(vo.getRemark());
                sysDeptMapper.insert(dept);

                codeToId.put(dept.getCode(), dept.getId());
                idToAncestors.put(dept.getId(), ancestors);
                created++;
            } else {
                // 使用 UpdateWrapper 显式写入 leader_id/remark，避免 updateById 跳过 null
                LambdaUpdateWrapper<SysDept> uw = new LambdaUpdateWrapper<SysDept>()
                        .eq(SysDept::getId, existing.getId())
                        .set(SysDept::getParentId, parentId)
                        .set(SysDept::getAncestors, ancestors)
                        .set(SysDept::getName, vo.getName())
                        .set(SysDept::getDeptType, vo.getDeptType())
                        .set(SysDept::getLeaderId, item.leaderId)
                        .set(SysDept::getPhone, vo.getPhone())
                        .set(SysDept::getSortNo, vo.getSort())
                        .set(SysDept::getStatus, vo.getStatus())
                        .set(SysDept::getRemark, vo.getRemark());
                sysDeptMapper.update(null, uw);

                idToAncestors.put(existing.getId(), ancestors);
                if ("MOVE".equals(vo.getAction())) {
                    moved++;
                } else {
                    updated++;
                }
            }
        }

        // 若存在调整上级，BFS 全量校验并重算受影响子树的 ancestors
        if (moved > 0) {
            recomputeAllAncestors();
        }

        DeptImportResultVO result = new DeptImportResultVO();
        result.setCreatedCount(created);
        result.setUpdatedCount(updated);
        result.setMovedCount(moved);
        result.setSkippedCount(analysis.preview.getSkipCount());
        result.setTotalProcessed(created + updated + moved);

        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("mode", normalizedMode);
        detail.put("created", created);
        detail.put("updated", updated);
        detail.put("moved", moved);
        detail.put("skipped", result.getSkippedCount());
        sysAuditLogService.record("DEPT", "IMPORT", "DEPT", "excel", detail, "SUCCESS", null);

        return result;
    }

    private ImportAnalysis analyzeImport(MultipartFile file, String mode) {
        validateUploadFile(file);

        List<SysDept> dbDepts = sysDeptMapper.selectList(new LambdaQueryWrapper<SysDept>()
                .orderByAsc(SysDept::getSortNo)
                .orderByAsc(SysDept::getId));
        Map<String, SysDept> dbByCode = new HashMap<>();
        Map<Long, String> dbCodeById = new HashMap<>();
        Map<Long, String> dbNameById = new HashMap<>();
        int existingRootCount = 0;
        for (SysDept d : dbDepts) {
            dbByCode.put(d.getCode(), d);
            dbCodeById.put(d.getId(), d.getCode());
            dbNameById.put(d.getId(), d.getName());
            if (d.getParentId() == null || d.getParentId() == 0L) {
                existingRootCount++;
            }
        }
        Map<String, String> dbParentCodeByCode = new HashMap<>();
        for (SysDept d : dbDepts) {
            String pCode = (d.getParentId() == null || d.getParentId() == 0L)
                    ? "" : dbCodeById.getOrDefault(d.getParentId(), "");
            dbParentCodeByCode.put(d.getCode(), pCode);
        }

        List<SysUser> allUsers = sysUserMapper.selectList(null);
        Map<String, SysUser> userByUsername = new HashMap<>();
        Map<String, List<SysUser>> usersByRealName = new HashMap<>();
        for (SysUser u : allUsers) {
            if (StringUtils.hasText(u.getUsername())) {
                userByUsername.put(u.getUsername().trim().toLowerCase(Locale.ROOT), u);
            }
            if (StringUtils.hasText(u.getRealName())) {
                usersByRealName.computeIfAbsent(u.getRealName().trim(), k -> new ArrayList<>()).add(u);
            }
        }

        List<ParsedImportRow> parsedRows = readExcelRows(file, userByUsername, usersByRealName);
        if (parsedRows.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "Excel 中没有可导入的数据行");
        }

        // 文件内编码查重
        Map<String, List<ParsedImportRow>> rowsByCode = new HashMap<>();
        for (ParsedImportRow item : parsedRows) {
            if (StringUtils.hasText(item.vo.getCode())) {
                rowsByCode.computeIfAbsent(item.vo.getCode(), k -> new ArrayList<>()).add(item);
            }
        }
        for (Map.Entry<String, List<ParsedImportRow>> entry : rowsByCode.entrySet()) {
            if (entry.getValue().size() > 1) {
                for (ParsedImportRow dup : entry.getValue()) {
                    dup.vo.getErrors().add("文件内科室编码重复：" + entry.getKey());
                }
            }
        }

        // 合并现有库与待导入行构建候选有向图
        Map<String, String> candidateParentByCode = new HashMap<>(dbParentCodeByCode);
        Map<String, String> candidateNameByCode = new HashMap<>();
        for (SysDept d : dbDepts) {
            candidateNameByCode.put(d.getCode(), d.getName());
        }

        List<ParsedImportRow> activeRows = new ArrayList<>();
        for (ParsedImportRow item : parsedRows) {
            DeptImportRowVO vo = item.vo;
            boolean existsInDb = StringUtils.hasText(vo.getCode()) && dbByCode.containsKey(vo.getCode());
            if (MODE_INSERT_ONLY.equals(mode) && existsInDb && vo.getErrors().isEmpty()) {
                vo.setAction("SKIP");
                continue;
            }
            if (StringUtils.hasText(vo.getCode()) && rowsByCode.getOrDefault(vo.getCode(), List.of()).size() == 1) {
                candidateParentByCode.put(vo.getCode(), vo.getParentCode());
                if (StringUtils.hasText(vo.getName())) {
                    candidateNameByCode.put(vo.getCode(), vo.getName());
                }
            }
            activeRows.add(item);
        }

        // 上级引用校验与环检测（支持跨库移动成环检测）
        for (ParsedImportRow item : activeRows) {
            DeptImportRowVO vo = item.vo;
            String code = vo.getCode();
            String parentCode = vo.getParentCode();
            if (!StringUtils.hasText(parentCode)) {
                if (!dbByCode.containsKey(code) && existingRootCount > 0) {
                    vo.getWarnings().add("上级编码为空，将作为新的顶级根科室导入");
                }
                continue;
            }
            if (parentCode.equals(code)) {
                vo.getErrors().add("上级科室编码不能指向自己");
                continue;
            }
            if (!candidateParentByCode.containsKey(parentCode)) {
                vo.getErrors().add("找不到上级科室编码：" + parentCode);
                continue;
            }
            vo.setResolvedParentName(candidateNameByCode.getOrDefault(parentCode, parentCode));

            String cycleDesc = detectCycleChain(code, candidateParentByCode);
            if (cycleDesc != null) {
                vo.getErrors().add("检测到循环上下级关系：" + cycleDesc);
            }
        }

        // 统计动作与汇总
        int createCount = 0;
        int updateCount = 0;
        int moveCount = 0;
        int skipCount = 0;
        int errorCount = 0;
        List<DeptImportRowVO> voList = new ArrayList<>(parsedRows.size());
        List<ParsedImportRow> commitableRows = new ArrayList<>();

        for (ParsedImportRow item : parsedRows) {
            DeptImportRowVO vo = item.vo;
            if (!vo.getErrors().isEmpty()) {
                vo.setAction("ERROR");
                errorCount++;
            } else if ("SKIP".equals(vo.getAction())) {
                skipCount++;
            } else {
                SysDept existing = dbByCode.get(vo.getCode());
                if (existing == null) {
                    vo.setAction("CREATE");
                    createCount++;
                } else {
                    String oldParentCode = dbParentCodeByCode.getOrDefault(vo.getCode(), "");
                    if (!oldParentCode.equals(vo.getParentCode())) {
                        vo.setAction("MOVE");
                        vo.setOldParentCode(oldParentCode);
                        moveCount++;
                    } else {
                        vo.setAction("UPDATE");
                        updateCount++;
                    }
                }
                commitableRows.add(item);
            }
            voList.add(vo);
        }

        DeptImportPreviewVO preview = new DeptImportPreviewVO();
        preview.setMode(mode);
        preview.setTotalCount(parsedRows.size());
        preview.setCreateCount(createCount);
        preview.setUpdateCount(updateCount);
        preview.setMoveCount(moveCount);
        preview.setSkipCount(skipCount);
        preview.setErrorCount(errorCount);
        preview.setCanCommit(errorCount == 0 && (createCount + updateCount + moveCount) > 0);
        preview.setRows(voList);

        return new ImportAnalysis(preview, commitableRows, dbDepts, dbByCode, candidateParentByCode);
    }

    private List<ParsedImportRow> readExcelRows(MultipartFile file,
                                                Map<String, SysUser> userByUsername,
                                                Map<String, List<SysUser>> usersByRealName) {
        DataFormatter formatter = new DataFormatter();
        try (InputStream is = file.getInputStream();
             XSSFWorkbook workbook = new XSSFWorkbook(is)) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "Excel 中未找到工作表");
            }
            Row headerRow = sheet.getRow(0);
            if (headerRow == null) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "Excel 首行表头不能为空");
            }

            Map<String, Integer> colIndexMap = mapHeaderColumns(headerRow, formatter);
            if (!colIndexMap.containsKey("code") || !colIndexMap.containsKey("name")) {
                throw new BusinessException(ResultCode.PARAM_ERROR,
                        "表头缺少必填列：「科室编码*」或「科室名称*」，请先下载最新模板");
            }

            List<ParsedImportRow> result = new ArrayList<>();
            int lastRow = sheet.getLastRowNum();
            for (int r = 1; r <= lastRow; r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }
                String code = getCellText(row, colIndexMap.get("code"), formatter);
                String name = getCellText(row, colIndexMap.get("name"), formatter);
                String parentCode = getCellText(row, colIndexMap.get("parentCode"), formatter);
                String deptTypeRaw = getCellText(row, colIndexMap.get("deptType"), formatter);
                String leaderUsername = getCellText(row, colIndexMap.get("leaderUsername"), formatter);
                String leaderName = getCellText(row, colIndexMap.get("leaderName"), formatter);
                String phone = getCellText(row, colIndexMap.get("phone"), formatter);
                String sortRaw = getCellText(row, colIndexMap.get("sort"), formatter);
                String statusRaw = getCellText(row, colIndexMap.get("status"), formatter);
                String remark = getCellText(row, colIndexMap.get("remark"), formatter);

                if (isAllBlank(code, name, parentCode, deptTypeRaw, leaderUsername, leaderName, phone, sortRaw, statusRaw, remark)) {
                    continue;
                }
                if (result.size() >= MAX_IMPORT_ROWS) {
                    throw new BusinessException(ResultCode.PARAM_ERROR, "单次导入最多支持 " + MAX_IMPORT_ROWS + " 行科室");
                }

                DeptImportRowVO vo = new DeptImportRowVO();
                vo.setRowNum(r + 1);
                vo.setCode(code);
                vo.setName(name);
                vo.setParentCode(parentCode);
                vo.setLeaderUsername(leaderUsername);
                vo.setLeaderName(leaderName);
                vo.setPhone(phone);
                vo.setRemark(StringUtils.hasText(remark) ? remark : null);

                if (!StringUtils.hasText(code)) {
                    vo.getErrors().add("科室编码不能为空");
                } else if (code.length() > 64) {
                    vo.getErrors().add("科室编码长度不能超过 64 个字符");
                }
                if (!StringUtils.hasText(name)) {
                    vo.getErrors().add("科室名称不能为空");
                } else if (name.length() > 128) {
                    vo.getErrors().add("科室名称长度不能超过 128 个字符");
                }
                if (phone.length() > 32) {
                    vo.getErrors().add("联系电话长度不能超过 32 个字符");
                }
                if (remark.length() > 255) {
                    vo.getErrors().add("备注长度不能超过 255 个字符");
                }

                // 科室类型映射
                if (!StringUtils.hasText(deptTypeRaw)) {
                    vo.setDeptType("CLINICAL");
                    vo.setDeptTypeLabel("临床科室");
                } else {
                    String mapped = DEPT_TYPE_INPUT_TO_CODE.get(deptTypeRaw);
                    if (mapped == null) {
                        mapped = DEPT_TYPE_INPUT_TO_CODE.get(deptTypeRaw.toUpperCase(Locale.ROOT));
                    }
                    if (mapped == null) {
                        vo.setDeptType(deptTypeRaw);
                        vo.setDeptTypeLabel(deptTypeRaw);
                        vo.getErrors().add("无法识别的科室类型：" + deptTypeRaw);
                    } else {
                        vo.setDeptType(mapped);
                        vo.setDeptTypeLabel(DEPT_TYPE_CODE_TO_LABEL.get(mapped));
                    }
                }

                // 排序号解析
                if (!StringUtils.hasText(sortRaw)) {
                    vo.setSort(0);
                } else {
                    try {
                        vo.setSort(Integer.parseInt(sortRaw));
                    } catch (NumberFormatException e) {
                        vo.setSort(0);
                        vo.getErrors().add("排序必须为整数：" + sortRaw);
                    }
                }

                // 状态解析
                if (!StringUtils.hasText(statusRaw)) {
                    vo.setStatus(1);
                } else {
                    String upper = statusRaw.toUpperCase(Locale.ROOT);
                    if ("启用".equals(statusRaw) || "正常".equals(statusRaw) || "1".equals(statusRaw) || "ENABLE".equals(upper)) {
                        vo.setStatus(1);
                    } else if ("停用".equals(statusRaw) || "禁用".equals(statusRaw) || "0".equals(statusRaw) || "DISABLE".equals(upper)) {
                        vo.setStatus(0);
                    } else {
                        vo.setStatus(1);
                        vo.getErrors().add("无法识别的状态：" + statusRaw + "（请填 启用/停用 或 1/0）");
                    }
                }

                // 负责人匹配（优先账号，姓名兜底防重名）
                Long leaderId = resolveImportLeader(vo, leaderUsername, leaderName, userByUsername, usersByRealName);
                result.add(new ParsedImportRow(vo, leaderId));
            }
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "无法解析 Excel 文件，请确认上传的是有效的 .xlsx 文件");
        }
    }

    private Long resolveImportLeader(DeptImportRowVO vo,
                                     String leaderUsername,
                                     String leaderName,
                                     Map<String, SysUser> userByUsername,
                                     Map<String, List<SysUser>> usersByRealName) {
        if (StringUtils.hasText(leaderUsername)) {
            SysUser hit = userByUsername.get(leaderUsername.toLowerCase(Locale.ROOT));
            if (hit == null) {
                vo.getErrors().add("未找到负责人账号：" + leaderUsername);
                return null;
            }
            vo.setLeaderName(hit.getRealName());
            return hit.getId();
        }
        if (StringUtils.hasText(leaderName)) {
            List<SysUser> hits = usersByRealName.getOrDefault(leaderName, List.of());
            if (hits.isEmpty()) {
                vo.getErrors().add("未找到负责人姓名：" + leaderName);
                return null;
            }
            if (hits.size() > 1) {
                vo.getErrors().add("存在多个同名负责人「" + leaderName + "」，请填写负责人账号区分");
                return null;
            }
            vo.setLeaderUsername(hits.get(0).getUsername());
            return hits.get(0).getId();
        }
        return null;
    }

    private Map<String, Integer> mapHeaderColumns(Row headerRow, DataFormatter formatter) {
        Map<String, Integer> map = new HashMap<>();
        for (int c = headerRow.getFirstCellNum(); c < headerRow.getLastCellNum(); c++) {
            String raw = formatter.formatCellValue(headerRow.getCell(c));
            if (!StringUtils.hasText(raw)) {
                continue;
            }
            String norm = raw.trim().replace("*", "").replace("＊", "").trim();
            switch (norm) {
                case "科室编码", "编码", "code" -> map.put("code", c);
                case "科室名称", "名称", "name" -> map.put("name", c);
                case "上级科室编码", "父科室编码", "parentCode", "parent_code" -> map.put("parentCode", c);
                case "科室类型", "类型", "deptType", "dept_type" -> map.put("deptType", c);
                case "负责人账号", "leaderUsername", "leader_username" -> map.put("leaderUsername", c);
                case "负责人姓名", "负责人", "leaderName", "leader_name" -> map.put("leaderName", c);
                case "联系电话", "电话", "phone" -> map.put("phone", c);
                case "排序", "排序号", "sort", "sortNo" -> map.put("sort", c);
                case "状态", "status" -> map.put("status", c);
                case "备注", "职能说明", "remark" -> map.put("remark", c);
                default -> {
                    // 忽略只读参考列（层级、上级科室名称、完整路径、成员数等）
                }
            }
        }
        return map;
    }

    private String detectCycleChain(String startCode, Map<String, String> parentMap) {
        LinkedHashSet<String> path = new LinkedHashSet<>();
        String cur = startCode;
        int guard = 0;
        while (StringUtils.hasText(cur) && guard++ <= parentMap.size() + 2) {
            if (path.contains(cur)) {
                List<String> list = new ArrayList<>(path);
                int idx = list.indexOf(cur);
                List<String> cycle = new ArrayList<>(list.subList(idx, list.size()));
                cycle.add(cur);
                return String.join(" → ", cycle);
            }
            path.add(cur);
            cur = parentMap.getOrDefault(cur, "");
        }
        return null;
    }

    private int computeDepth(String code, Map<String, String> parentMap, Map<String, Integer> cache) {
        Integer hit = cache.get(code);
        if (hit != null) {
            return hit;
        }
        String parent = parentMap.getOrDefault(code, "");
        int depth = StringUtils.hasText(parent) ? computeDepth(parent, parentMap, cache) + 1 : 0;
        cache.put(code, depth);
        return depth;
    }

    private void recomputeAllAncestors() {
        List<SysDept> all = sysDeptMapper.selectList(null);
        Map<Long, List<SysDept>> childrenMap = new HashMap<>();
        for (SysDept d : all) {
            long pid = d.getParentId() == null ? 0L : d.getParentId();
            childrenMap.computeIfAbsent(pid, k -> new ArrayList<>()).add(d);
        }
        Deque<SysDept> queue = new ArrayDeque<>();
        for (SysDept root : childrenMap.getOrDefault(0L, List.of())) {
            if (!"0".equals(root.getAncestors())) {
                sysDeptMapper.update(null, new LambdaUpdateWrapper<SysDept>()
                        .eq(SysDept::getId, root.getId())
                        .set(SysDept::getAncestors, "0"));
                root.setAncestors("0");
            }
            queue.add(root);
        }
        while (!queue.isEmpty()) {
            SysDept parent = queue.poll();
            String childAncestors = parent.getAncestors() + "," + parent.getId();
            for (SysDept child : childrenMap.getOrDefault(parent.getId(), List.of())) {
                if (!childAncestors.equals(child.getAncestors())) {
                    sysDeptMapper.update(null, new LambdaUpdateWrapper<SysDept>()
                            .eq(SysDept::getId, child.getId())
                            .set(SysDept::getAncestors, childAncestors));
                    child.setAncestors(childAncestors);
                }
                queue.add(child);
            }
        }
    }

    private Set<Long> computeVisibleIds(List<SysDept> allDepts,
                                        Map<Long, SysDept> deptById,
                                        Map<Long, SysUser> userById,
                                        DeptExportDTO dto) {
        if (dto == null
                || (!StringUtils.hasText(dto.getName())
                && !StringUtils.hasText(dto.getLeaderName())
                && dto.getStatus() == null)) {
            return null;
        }
        String nameKw = dto.getName() == null ? "" : dto.getName().trim().toLowerCase(Locale.ROOT);
        String leaderKw = dto.getLeaderName() == null ? "" : dto.getLeaderName().trim().toLowerCase(Locale.ROOT);
        boolean keepAncestors = !Boolean.FALSE.equals(dto.getIncludeAncestors());

        Set<Long> matched = new HashSet<>();
        for (SysDept d : allDepts) {
            boolean okName = nameKw.isEmpty() || (d.getName() != null && d.getName().toLowerCase(Locale.ROOT).contains(nameKw));
            SysUser leader = d.getLeaderId() == null ? null : userById.get(d.getLeaderId());
            String leaderName = leader == null || leader.getRealName() == null ? "" : leader.getRealName().toLowerCase(Locale.ROOT);
            boolean okLeader = leaderKw.isEmpty() || leaderName.contains(leaderKw);
            boolean okStatus = dto.getStatus() == null || dto.getStatus().equals(d.getStatus());
            if (okName && okLeader && okStatus) {
                matched.add(d.getId());
                if (keepAncestors && StringUtils.hasText(d.getAncestors())) {
                    for (String seg : d.getAncestors().split(",")) {
                        try {
                            long ancId = Long.parseLong(seg.trim());
                            if (ancId > 0L && deptById.containsKey(ancId)) {
                                matched.add(ancId);
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            }
        }
        return matched;
    }

    private void flattenDfs(Long parentId,
                            int level,
                            String parentPath,
                            Map<Long, List<SysDept>> childrenMap,
                            Set<Long> visibleIds,
                            List<ExportFlatNode> out) {
        List<SysDept> children = childrenMap.getOrDefault(parentId, List.of());
        for (SysDept d : children) {
            if (visibleIds != null && !visibleIds.contains(d.getId())) {
                continue;
            }
            String fullPath = parentPath.isEmpty() ? nullToEmpty(d.getName()) : parentPath + "/" + nullToEmpty(d.getName());
            out.add(new ExportFlatNode(d, level, fullPath));
            flattenDfs(d.getId(), level + 1, fullPath, childrenMap, visibleIds, out);
        }
    }

    private void writeHeaderRow(Sheet sheet, String[] headers, CellStyle headerStyle) {
        Row header = sheet.createRow(0);
        header.setHeightInPoints(26);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }
    }

    private void applySheetDecorations(Sheet sheet, int colCount, int validationLastRow) {
        for (int i = 0; i < colCount; i++) {
            sheet.setColumnWidth(i, COLUMN_WIDTHS[i] * 256);
        }
        sheet.createFreezePane(0, 1);

        DataValidationHelper helper = sheet.getDataValidationHelper();
        DataValidationConstraint typeConstraint = helper.createExplicitListConstraint(DEPT_TYPE_LABELS);
        DataValidation typeVal = helper.createValidation(typeConstraint,
                new CellRangeAddressList(1, validationLastRow, 6, 6));
        typeVal.setShowErrorBox(true);
        sheet.addValidationData(typeVal);

        DataValidationConstraint statusConstraint = helper.createExplicitListConstraint(new String[]{"启用", "停用"});
        DataValidation statusVal = helper.createValidation(statusConstraint,
                new CellRangeAddressList(1, validationLastRow, 11, 11));
        statusVal.setShowErrorBox(true);
        sheet.addValidationData(statusVal);
    }

    private void addGuideSheet(XSSFWorkbook workbook) {
        Sheet guide = workbook.createSheet("填写说明");
        String[][] lines = {
                {"字段 / 规则", "说明"},
                {"科室编码*", "必填且唯一（对应 sys_dept.code），用于新增与更新匹配，请勿在同一文件内重复。"},
                {"科室名称*", "必填；导出的视觉缩进采用单元格属性，文本本身不含空格，可直接原样回导。"},
                {"上级科室编码", "填写父节点的科室编码，根节点留空；子行写在父行前面也可自动按拓扑序导入。"},
                {"科室类型", "支持下拉选择中文标签或填英文码：HOSPITAL / CENTER / CLINICAL / TECH / ADMIN（留空默认临床科室）。"},
                {"负责人账号 / 姓名", "优先按负责人账号（sys_user.username）精确匹配；仅填姓名且出现重名时会报错提示。"},
                {"状态", "支持 启用/停用 或 1/0（留空默认启用）。"},
                {"参考列", "层级、上级科室名称、完整路径、成员数均为只读参考列，导入时自动忽略。"},
                {"重复编码策略", "支持「按编码新增并更新（默认）」与「仅新增跳过已有」两种模式，可在导入弹窗切换。"},
                {"事务与环检测", "整批原子事务：若存在找不到上级、循环引用或字段错误，整批不入库并提示全部错误行。"}
        };
        CellStyle headerStyle = createHeaderStyle(workbook);
        CellStyle bodyStyle = createBodyStyle(workbook, 0);
        for (int i = 0; i < lines.length; i++) {
            Row row = guide.createRow(i);
            for (int c = 0; c < 2; c++) {
                Cell cell = row.createCell(c);
                cell.setCellValue(lines[i][c]);
                cell.setCellStyle(i == 0 ? headerStyle : bodyStyle);
            }
        }
        guide.setColumnWidth(0, 22 * 256);
        guide.setColumnWidth(1, 78 * 256);
    }

    private CellStyle createHeaderStyle(XSSFWorkbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 11);
        font.setColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.PALE_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        applyThinBorder(style);
        return style;
    }

    private CellStyle createBodyStyle(XSSFWorkbook workbook, int indent) {
        CellStyle style = workbook.createCellStyle();
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        if (indent > 0) {
            style.setIndention((short) Math.min(indent, 15));
        }
        applyThinBorder(style);
        return style;
    }

    private void applyThinBorder(CellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setTopBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setBottomBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setLeftBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setRightBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
    }

    private void validateUploadFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "请选择要导入的 .xlsx 文件");
        }
        if (file.getSize() > MAX_EXCEL_BYTES) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "Excel 文件大小不能超过 5MB");
        }
        String name = file.getOriginalFilename();
        if (!StringUtils.hasText(name) || !name.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "仅支持上传 .xlsx 格式的 Excel 文件");
        }
    }

    private String normalizeMode(String mode) {
        if (MODE_INSERT_ONLY.equalsIgnoreCase(mode)) {
            return MODE_INSERT_ONLY;
        }
        return MODE_UPSERT;
    }

    private String getCellText(Row row, Integer colIdx, DataFormatter formatter) {
        if (colIdx == null) {
            return "";
        }
        Cell cell = row.getCell(colIdx);
        if (cell == null) {
            return "";
        }
        return formatter.formatCellValue(cell).trim();
    }

    private boolean isAllBlank(String... values) {
        for (String v : values) {
            if (StringUtils.hasText(v)) {
                return false;
            }
        }
        return true;
    }

    private String nullToEmpty(String val) {
        return val == null ? "" : val;
    }

    private record ExportFlatNode(SysDept dept, int level, String fullPath) {
    }

    private record ParsedImportRow(DeptImportRowVO vo, Long leaderId) {
    }

    private record ImportAnalysis(
            DeptImportPreviewVO preview,
            List<ParsedImportRow> activeRows,
            List<SysDept> dbDepts,
            Map<String, SysDept> dbByCode,
            Map<String, String> candidateParentByCode
    ) {
    }
}
