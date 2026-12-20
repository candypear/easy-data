package com.easydata.pipeline;

import com.easydata.vo.PipelinePreviewVO;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 7 大 P0 二次加工算子确定性编译器：
 * 逐步推导输出列 Schema（保留 originColumn 血缘与 masked 状态）、校验断链引用、检测顺序风险并生成参数化 DuckDB SQL。
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
public class PipelineCompiler {

    public static final String ROW_NUM_COL = "__ed_rn";

    private final MaskPresetCatalog maskPresetCatalog;

    public PipelineCompiler(MaskPresetCatalog maskPresetCatalog) {
        this.maskPresetCatalog = maskPresetCatalog;
    }

    public CompileResult compile(List<ColumnSchema> initialSchema, List<PipelineStep> steps) {
        List<ColumnSchema> current = initialSchema.stream().map(ColumnSchema::copy).collect(Collectors.toList());
        List<CompiledStage> stages = new ArrayList<>();
        List<PipelinePreviewVO.StepError> errors = new ArrayList<>();
        List<String> orderWarnings = new ArrayList<>();

        if (steps == null || steps.isEmpty()) {
            return new CompileResult(stages, current, errors, orderWarnings);
        }

        boolean seenMask = false;
        String prevTable = "__ed_stage_0";
        int stageSeq = 0;

        for (int i = 0; i < steps.size(); i++) {
            PipelineStep step = steps.get(i);
            if (step == null || !step.isEffectivelyEnabled()) {
                continue;
            }
            String stepId = StringUtils.hasText(step.getStepId()) ? step.getStepId() : ("step_" + (i + 1));
            String type = step.getType() == null ? "" : step.getType().trim().toUpperCase();
            stageSeq++;
            String nextTable = "__ed_stage_" + stageSeq;

            if (seenMask && (PipelineStep.TYPE_DEDUP.equals(type) || PipelineStep.TYPE_GROUP_AGG.equals(type))) {
                orderWarnings.add("检测到脱敏（MASK）步骤位于去重/聚合（" + type
                        + "）之前，可能导致不同原始值脱敏后碰撞合并，建议调整为「过滤 → 去重/聚合 → 排序 → 脱敏 → 列裁剪 → 改列名」。");
            }

            switch (type) {
                case PipelineStep.TYPE_FILTER -> compileFilter(stepId, prevTable, nextTable, step.safeConfig(), current, stages, errors);
                case PipelineStep.TYPE_DEDUP -> compileDedup(stepId, prevTable, nextTable, step.safeConfig(), current, stages, errors);
                case PipelineStep.TYPE_GROUP_AGG -> current = compileGroupAgg(stepId, prevTable, nextTable, step.safeConfig(), current, stages, errors);
                case PipelineStep.TYPE_SORT -> compileSort(stepId, prevTable, nextTable, step.safeConfig(), current, stages, errors);
                case PipelineStep.TYPE_MASK -> {
                    seenMask = true;
                    current = compileMask(stepId, prevTable, nextTable, step.safeConfig(), current, stages, errors);
                }
                case PipelineStep.TYPE_SELECT_REORDER -> current = compileSelectReorder(stepId, prevTable, nextTable, step.safeConfig(), current, stages, errors);
                case PipelineStep.TYPE_RENAME -> current = compileRename(stepId, prevTable, nextTable, step.safeConfig(), current, stages, errors);
                default -> errors.add(new PipelinePreviewVO.StepError(stepId, type, "不支持的加工算子类型：" + step.getType()));
            }
            prevTable = nextTable;
        }

        return new CompileResult(stages, current, errors, orderWarnings);
    }

    @SuppressWarnings("unchecked")
    private void compileFilter(String stepId, String prevTable, String nextTable,
                               Map<String, Object> config, List<ColumnSchema> schema,
                               List<CompiledStage> stages, List<PipelinePreviewVO.StepError> errors) {
        Object rawRules = config.get("rules");
        if (!(rawRules instanceof List<?> ruleList) || ruleList.isEmpty()) {
            // 空规则透传
            stages.add(new CompiledStage(stepId, PipelineStep.TYPE_FILTER, nextTable,
                    "CREATE TABLE " + nextTable + " AS SELECT * FROM " + prevTable, List.of(), Collections.emptyMap()));
            return;
        }
        String logic = "OR".equalsIgnoreCase(str(config.get("logic"))) ? " OR " : " AND ";
        Map<String, ColumnSchema> colMap = toMap(schema);
        List<String> predicates = new ArrayList<>();
        List<Object> params = new ArrayList<>();

        for (Object item : ruleList) {
            if (!(item instanceof Map<?, ?> rm)) {
                continue;
            }
            Map<String, Object> r = (Map<String, Object>) rm;
            String colName = str(r.get("column"));
            String op = str(r.get("op")).toUpperCase();
            ColumnSchema col = colMap.get(colName);
            if (col == null) {
                errors.add(new PipelinePreviewVO.StepError(stepId, PipelineStep.TYPE_FILTER,
                        "过滤引用的列不存在或已被上游删除/改名：" + colName));
                continue;
            }
            String qCol = quote(colName);
            Object val = r.get("value");

            switch (op) {
                case "EQ" -> {
                    predicates.add(qCol + " = ?");
                    params.add(coerceParam(val, col));
                }
                case "NEQ" -> {
                    predicates.add("(" + qCol + " IS NULL OR " + qCol + " <> ?)");
                    params.add(coerceParam(val, col));
                }
                case "GT" -> {
                    predicates.add(qCol + " > ?");
                    params.add(coerceParam(val, col));
                }
                case "GTE" -> {
                    predicates.add(qCol + " >= ?");
                    params.add(coerceParam(val, col));
                }
                case "LT" -> {
                    predicates.add(qCol + " < ?");
                    params.add(coerceParam(val, col));
                }
                case "LTE" -> {
                    predicates.add(qCol + " <= ?");
                    params.add(coerceParam(val, col));
                }
                case "CONTAINS" -> {
                    predicates.add("CAST(" + qCol + " AS VARCHAR) ILIKE ?");
                    params.add("%" + (val == null ? "" : String.valueOf(val)) + "%");
                }
                case "IS_NULL" -> predicates.add("(" + qCol + " IS NULL OR CAST(" + qCol + " AS VARCHAR) = '')");
                case "NOT_NULL" -> predicates.add("(" + qCol + " IS NOT NULL AND CAST(" + qCol + " AS VARCHAR) <> '')");
                case "IN", "NOT_IN" -> {
                    List<Object> vals = toList(val);
                    if (vals.isEmpty()) {
                        errors.add(new PipelinePreviewVO.StepError(stepId, PipelineStep.TYPE_FILTER,
                                "列【" + colName + "】的 " + op + " 过滤值不能为空"));
                    } else {
                        String qs = vals.stream().map(x -> "?").collect(Collectors.joining(", "));
                        predicates.add(qCol + ("IN".equals(op) ? " IN (" : " NOT IN (") + qs + ")");
                        for (Object v : vals) {
                            params.add(coerceParam(v, col));
                        }
                    }
                }
                case "BETWEEN" -> {
                    List<Object> vals = toList(val);
                    Object v1 = vals.size() >= 1 ? vals.get(0) : r.get("valueFrom");
                    Object v2 = vals.size() >= 2 ? vals.get(1) : r.get("valueTo");
                    if (v1 == null || v2 == null) {
                        errors.add(new PipelinePreviewVO.StepError(stepId, PipelineStep.TYPE_FILTER,
                                "列【" + colName + "】的 BETWEEN 过滤需要起止两个值"));
                    } else {
                        predicates.add("(" + qCol + " >= ? AND " + qCol + " <= ?)");
                        params.add(coerceParam(v1, col));
                        params.add(coerceParam(v2, col));
                    }
                }
                default -> errors.add(new PipelinePreviewVO.StepError(stepId, PipelineStep.TYPE_FILTER,
                        "不支持的过滤操作符：" + op));
            }
        }

        String whereClause = predicates.isEmpty() ? "1 = 1" : String.join(logic, predicates);
        String sql = "CREATE TABLE " + nextTable + " AS SELECT * FROM " + prevTable + " WHERE " + whereClause;
        stages.add(new CompiledStage(stepId, PipelineStep.TYPE_FILTER, nextTable, sql, params, Collections.emptyMap()));
    }

    private void compileDedup(String stepId, String prevTable, String nextTable,
                              Map<String, Object> config, List<ColumnSchema> schema,
                              List<CompiledStage> stages, List<PipelinePreviewVO.StepError> errors) {
        String mode = str(config.get("mode")).toUpperCase();
        if (mode.isEmpty()) {
            mode = "ALL";
        }
        String keep = "LAST".equalsIgnoreCase(str(config.get("keep"))) ? "DESC" : "ASC";

        List<String> keyCols;
        if ("COLUMNS".equals(mode)) {
            keyCols = toStringList(config.get("columns"));
            if (keyCols.isEmpty()) {
                errors.add(new PipelinePreviewVO.StepError(stepId, PipelineStep.TYPE_DEDUP, "按列去重时必须至少选择 1 个去重键列"));
                keyCols = schema.stream().map(ColumnSchema::getName).toList();
            } else {
                Set<String> valid = schema.stream().map(ColumnSchema::getName).collect(Collectors.toSet());
                for (String c : keyCols) {
                    if (!valid.contains(c)) {
                        errors.add(new PipelinePreviewVO.StepError(stepId, PipelineStep.TYPE_DEDUP,
                                "去重引用的列不存在：" + c));
                    }
                }
            }
        } else {
            keyCols = schema.stream().map(ColumnSchema::getName).toList();
        }

        String partitionBy = keyCols.stream().map(PipelineCompiler::quote).collect(Collectors.joining(", "));
        String sql = "CREATE TABLE " + nextTable + " AS SELECT * FROM " + prevTable
                + " QUALIFY ROW_NUMBER() OVER (PARTITION BY " + partitionBy
                + " ORDER BY " + quote(ROW_NUM_COL) + " " + keep + ") = 1";
        stages.add(new CompiledStage(stepId, PipelineStep.TYPE_DEDUP, nextTable, sql, List.of(), Collections.emptyMap()));
    }

    @SuppressWarnings("unchecked")
    private List<ColumnSchema> compileGroupAgg(String stepId, String prevTable, String nextTable,
                                               Map<String, Object> config, List<ColumnSchema> schema,
                                               List<CompiledStage> stages, List<PipelinePreviewVO.StepError> errors) {
        Map<String, ColumnSchema> colMap = toMap(schema);
        List<String> groupBy = toStringList(config.get("groupBy"));
        Object rawMetrics = config.get("metrics");
        List<Map<String, Object>> metrics = new ArrayList<>();
        if (rawMetrics instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> m) {
                    metrics.add((Map<String, Object>) m);
                }
            }
        }
        if (groupBy.isEmpty() && metrics.isEmpty()) {
            errors.add(new PipelinePreviewVO.StepError(stepId, PipelineStep.TYPE_GROUP_AGG, "分组聚合至少需要配置分组列或聚合指标"));
            stages.add(new CompiledStage(stepId, PipelineStep.TYPE_GROUP_AGG, nextTable,
                    "CREATE TABLE " + nextTable + " AS SELECT * FROM " + prevTable, List.of(), Collections.emptyMap()));
            return schema;
        }

        List<String> selectExprs = new ArrayList<>();
        List<String> groupExprs = new ArrayList<>();
        List<ColumnSchema> nextSchema = new ArrayList<>();
        Set<String> outputNames = new HashSet<>();

        for (String g : groupBy) {
            ColumnSchema src = colMap.get(g);
            if (src == null) {
                errors.add(new PipelinePreviewVO.StepError(stepId, PipelineStep.TYPE_GROUP_AGG, "分组列不存在：" + g));
                continue;
            }
            String q = quote(g);
            selectExprs.add(q);
            groupExprs.add(q);
            nextSchema.add(src.copy());
            outputNames.add(g);
        }

        for (int i = 0; i < metrics.size(); i++) {
            Map<String, Object> m = metrics.get(i);
            String agg = str(m.get("agg")).toUpperCase();
            String colName = str(m.get("column"));
            String alias = str(m.get("alias"));
            if (alias.isEmpty()) {
                alias = agg.toLowerCase() + "_" + (colName.isEmpty() || "*".equals(colName) ? ("col" + (i + 1)) : colName);
            }
            if (!outputNames.add(alias)) {
                errors.add(new PipelinePreviewVO.StepError(stepId, PipelineStep.TYPE_GROUP_AGG, "聚合结果列名重复：" + alias));
            }
            Integer scale = intObj(m.get("scale"));

            boolean starAllowed = "COUNT".equals(agg) && (colName.isEmpty() || "*".equals(colName));
            ColumnSchema src = starAllowed ? null : colMap.get(colName);
            if (!starAllowed && src == null) {
                errors.add(new PipelinePreviewVO.StepError(stepId, PipelineStep.TYPE_GROUP_AGG, "聚合指标列不存在：" + colName));
                continue;
            }
            String qCol = starAllowed ? "*" : quote(colName);
            String qAlias = quote(alias);
            String expr;
            String outType;
            switch (agg) {
                case "COUNT" -> {
                    expr = "COUNT(" + qCol + ") AS " + qAlias;
                    outType = "BIGINT";
                }
                case "COUNT_DISTINCT" -> {
                    expr = "COUNT(DISTINCT " + qCol + ") AS " + qAlias;
                    outType = "BIGINT";
                }
                case "SUM" -> {
                    String inner = "SUM(TRY_CAST(" + qCol + " AS DECIMAL(38, 10)))";
                    expr = (scale != null ? "ROUND(" + inner + ", " + Math.max(0, Math.min(scale, 8)) + ")" : inner) + " AS " + qAlias;
                    outType = "DECIMAL";
                }
                case "AVG" -> {
                    int s = scale != null ? Math.max(0, Math.min(scale, 8)) : 2;
                    expr = "ROUND(AVG(TRY_CAST(" + qCol + " AS DECIMAL(38, 10))), " + s + ") AS " + qAlias;
                    outType = "DECIMAL";
                }
                case "MAX" -> {
                    expr = "MAX(" + qCol + ") AS " + qAlias;
                    outType = src != null ? src.getDataType() : "VARCHAR";
                }
                case "MIN" -> {
                    expr = "MIN(" + qCol + ") AS " + qAlias;
                    outType = src != null ? src.getDataType() : "VARCHAR";
                }
                default -> {
                    errors.add(new PipelinePreviewVO.StepError(stepId, PipelineStep.TYPE_GROUP_AGG, "不支持的聚合函数：" + agg));
                    continue;
                }
            }
            selectExprs.add(expr);
            nextSchema.add(new ColumnSchema(alias, src != null ? src.getOriginColumn() : alias, outType, false, null));
        }

        if (selectExprs.isEmpty()) {
            return schema;
        }
        String innerSql = "SELECT " + String.join(", ", selectExprs) + " FROM " + prevTable
                + (groupExprs.isEmpty() ? "" : " GROUP BY " + String.join(", ", groupExprs));
        // 重新生成行号列 __ed_rn 以便下游步骤可继续安全去重
        String sql = "CREATE TABLE " + nextTable + " AS SELECT ROW_NUMBER() OVER () AS " + quote(ROW_NUM_COL)
                + ", __agg.* FROM (" + innerSql + ") __agg";
        stages.add(new CompiledStage(stepId, PipelineStep.TYPE_GROUP_AGG, nextTable, sql, List.of(), Collections.emptyMap()));
        return nextSchema;
    }

    @SuppressWarnings("unchecked")
    private void compileSort(String stepId, String prevTable, String nextTable,
                             Map<String, Object> config, List<ColumnSchema> schema,
                             List<CompiledStage> stages, List<PipelinePreviewVO.StepError> errors) {
        Object rawOrders = config.get("orders");
        if (!(rawOrders instanceof List<?> list) || list.isEmpty()) {
            stages.add(new CompiledStage(stepId, PipelineStep.TYPE_SORT, nextTable,
                    "CREATE TABLE " + nextTable + " AS SELECT * FROM " + prevTable, List.of(), Collections.emptyMap()));
            return;
        }
        Set<String> validCols = schema.stream().map(ColumnSchema::getName).collect(Collectors.toSet());
        List<String> orderClauses = new ArrayList<>();
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> m)) {
                continue;
            }
            Map<String, Object> o = (Map<String, Object>) m;
            String colName = str(o.get("column"));
            if (!validCols.contains(colName)) {
                errors.add(new PipelinePreviewVO.StepError(stepId, PipelineStep.TYPE_SORT, "排序引用的列不存在：" + colName));
                continue;
            }
            String dir = "DESC".equalsIgnoreCase(str(o.get("dir"))) ? "DESC" : "ASC";
            String nulls = "FIRST".equalsIgnoreCase(str(o.get("nulls"))) ? "NULLS FIRST" : "NULLS LAST";
            orderClauses.add(quote(colName) + " " + dir + " " + nulls);
        }
        String sql = "CREATE TABLE " + nextTable + " AS SELECT * FROM " + prevTable
                + (orderClauses.isEmpty() ? "" : " ORDER BY " + String.join(", ", orderClauses));
        stages.add(new CompiledStage(stepId, PipelineStep.TYPE_SORT, nextTable, sql, List.of(), Collections.emptyMap()));
    }

    @SuppressWarnings("unchecked")
    private List<ColumnSchema> compileMask(String stepId, String prevTable, String nextTable,
                                           Map<String, Object> config, List<ColumnSchema> schema,
                                           List<CompiledStage> stages, List<PipelinePreviewVO.StepError> errors) {
        Object rawRules = config.get("rules");
        if (!(rawRules instanceof List<?> list) || list.isEmpty()) {
            stages.add(new CompiledStage(stepId, PipelineStep.TYPE_MASK, nextTable,
                    "CREATE TABLE " + nextTable + " AS SELECT * FROM " + prevTable, List.of(), Collections.emptyMap()));
            return schema;
        }
        Map<String, Map<String, Object>> ruleByCol = new LinkedHashMap<>();
        Set<String> validCols = schema.stream().map(ColumnSchema::getName).collect(Collectors.toSet());
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> m)) {
                continue;
            }
            Map<String, Object> r = (Map<String, Object>) m;
            String col = str(r.get("column"));
            if (!validCols.contains(col)) {
                errors.add(new PipelinePreviewVO.StepError(stepId, PipelineStep.TYPE_MASK, "脱敏引用的列不存在：" + col));
                continue;
            }
            ruleByCol.put(col, r);
        }

        List<String> selectExprs = new ArrayList<>();
        selectExprs.add(quote(ROW_NUM_COL));
        List<Object> params = new ArrayList<>();
        Map<String, String> hmacColSaltScopes = new LinkedHashMap<>();
        List<ColumnSchema> nextSchema = new ArrayList<>(schema.size());

        for (ColumnSchema col : schema) {
            ColumnSchema copy = col.copy();
            Map<String, Object> rule = ruleByCol.get(col.getName());
            String qCol = quote(col.getName());
            if (rule == null) {
                selectExprs.add(qCol);
            } else {
                String preset = str(rule.get("preset")).toUpperCase();
                if (preset.isEmpty()) {
                    preset = "CUSTOM_MASK";
                }
                copy.setMasked(true);
                copy.setMaskPreset(preset);
                copy.setDataType("VARCHAR");
                if (maskPresetCatalog.isHmacPreset(preset)) {
                    // 安全红线：平台密钥永不进入 DuckDB SQL；此处转为 VARCHAR 后由 Java 侧加盐 HMAC-SHA256 覆写
                    selectExprs.add("CAST(" + qCol + " AS VARCHAR) AS " + qCol);
                    String saltScope = str(rule.get("saltScope"));
                    hmacColSaltScopes.put(col.getName(), saltScope.isEmpty() ? "REQUEST" : saltScope.toUpperCase());
                } else {
                    MaskPresetCatalog.MaskSqlExpr expr = maskPresetCatalog.compileDuckDbExpression(qCol, rule);
                    selectExprs.add(expr.expression() + " AS " + qCol);
                    params.addAll(expr.params());
                }
            }
            nextSchema.add(copy);
        }

        String sql = "CREATE TABLE " + nextTable + " AS SELECT " + String.join(", ", selectExprs) + " FROM " + prevTable;
        stages.add(new CompiledStage(stepId, PipelineStep.TYPE_MASK, nextTable, sql, params, hmacColSaltScopes));
        return nextSchema;
    }

    private List<ColumnSchema> compileSelectReorder(String stepId, String prevTable, String nextTable,
                                                    Map<String, Object> config, List<ColumnSchema> schema,
                                                    List<CompiledStage> stages, List<PipelinePreviewVO.StepError> errors) {
        List<String> wanted = toStringList(config.get("columns"));
        if (wanted.isEmpty()) {
            errors.add(new PipelinePreviewVO.StepError(stepId, PipelineStep.TYPE_SELECT_REORDER, "列裁剪至少保留 1 列"));
            return schema;
        }
        Map<String, ColumnSchema> colMap = toMap(schema);
        List<String> selectExprs = new ArrayList<>();
        selectExprs.add(quote(ROW_NUM_COL));
        List<ColumnSchema> nextSchema = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (String colName : wanted) {
            ColumnSchema col = colMap.get(colName);
            if (col == null) {
                errors.add(new PipelinePreviewVO.StepError(stepId, PipelineStep.TYPE_SELECT_REORDER, "列裁剪引用的列不存在：" + colName));
                continue;
            }
            if (!seen.add(colName)) {
                continue;
            }
            selectExprs.add(quote(colName));
            nextSchema.add(col.copy());
        }

        String sql = "CREATE TABLE " + nextTable + " AS SELECT " + String.join(", ", selectExprs) + " FROM " + prevTable;
        stages.add(new CompiledStage(stepId, PipelineStep.TYPE_SELECT_REORDER, nextTable, sql, List.of(), Collections.emptyMap()));
        return nextSchema;
    }

    @SuppressWarnings("unchecked")
    private List<ColumnSchema> compileRename(String stepId, String prevTable, String nextTable,
                                             Map<String, Object> config, List<ColumnSchema> schema,
                                             List<CompiledStage> stages, List<PipelinePreviewVO.StepError> errors) {
        Object rawMappings = config.get("mappings");
        Map<String, String> renameMap = new LinkedHashMap<>();
        if (rawMappings instanceof List<?> list) {
            for (Object item : list) {
                if (!(item instanceof Map<?, ?> m)) {
                    continue;
                }
                Map<String, Object> pair = (Map<String, Object>) m;
                String from = str(pair.get("from"));
                String to = str(pair.get("to"));
                if (from.isEmpty()) {
                    continue;
                }
                if (to.isEmpty()) {
                    errors.add(new PipelinePreviewVO.StepError(stepId, PipelineStep.TYPE_RENAME, "列【" + from + "】的新列名不能为空"));
                    continue;
                }
                renameMap.put(from, to);
            }
        }

        Map<String, ColumnSchema> colMap = toMap(schema);
        for (String from : renameMap.keySet()) {
            if (!colMap.containsKey(from)) {
                errors.add(new PipelinePreviewVO.StepError(stepId, PipelineStep.TYPE_RENAME, "改名引用的源列不存在：" + from));
            }
        }

        List<String> selectExprs = new ArrayList<>();
        selectExprs.add(quote(ROW_NUM_COL));
        List<ColumnSchema> nextSchema = new ArrayList<>(schema.size());
        Set<String> targetNames = new HashSet<>();

        for (ColumnSchema col : schema) {
            ColumnSchema copy = col.copy();
            String newName = renameMap.getOrDefault(col.getName(), col.getName());
            if (!targetNames.add(newName)) {
                errors.add(new PipelinePreviewVO.StepError(stepId, PipelineStep.TYPE_RENAME, "改名后存在重名列：" + newName));
            }
            // 关键安全规则：保留 originColumn 原始列血缘与 masked 状态，防止改名绕过敏感探测！
            copy.setName(newName);
            if (newName.equals(col.getName())) {
                selectExprs.add(quote(col.getName()));
            } else {
                selectExprs.add(quote(col.getName()) + " AS " + quote(newName));
            }
            nextSchema.add(copy);
        }

        String sql = "CREATE TABLE " + nextTable + " AS SELECT " + String.join(", ", selectExprs) + " FROM " + prevTable;
        stages.add(new CompiledStage(stepId, PipelineStep.TYPE_RENAME, nextTable, sql, List.of(), Collections.emptyMap()));
        return nextSchema;
    }

    public static String quote(String ident) {
        return "\"" + ident.replace("\"", "\"\"") + "\"";
    }

    private Object coerceParam(Object raw, ColumnSchema col) {
        if (raw == null) {
            return null;
        }
        String dt = col.getDataType() == null ? "VARCHAR" : col.getDataType().toUpperCase();
        if ("BIGINT".equals(dt)) {
            if (raw instanceof Number n) {
                return n.longValue();
            }
            try {
                return Long.parseLong(String.valueOf(raw).trim());
            } catch (NumberFormatException ignored) {
            }
        } else if ("DECIMAL".equals(dt) || "DOUBLE".equals(dt)) {
            if (raw instanceof BigDecimal bd) {
                return bd;
            }
            if (raw instanceof Number n) {
                return new BigDecimal(n.toString());
            }
            try {
                return new BigDecimal(String.valueOf(raw).trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return String.valueOf(raw);
    }

    private Map<String, ColumnSchema> toMap(List<ColumnSchema> schema) {
        Map<String, ColumnSchema> map = new HashMap<>();
        for (ColumnSchema c : schema) {
            map.put(c.getName(), c);
        }
        return map;
    }

    private String str(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }

    private Integer intObj(Object o) {
        if (o instanceof Number n) {
            return n.intValue();
        }
        if (o != null) {
            try {
                return Integer.parseInt(String.valueOf(o).trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    private List<Object> toList(Object raw) {
        if (raw instanceof List<?> list) {
            return new ArrayList<>(list);
        }
        if (raw != null && !String.valueOf(raw).isBlank()) {
            String[] parts = String.valueOf(raw).split(",");
            List<Object> out = new ArrayList<>();
            for (String p : parts) {
                if (!p.isBlank()) {
                    out.add(p.trim());
                }
            }
            return out;
        }
        return Collections.emptyList();
    }

    private List<String> toStringList(Object raw) {
        if (raw instanceof List<?> list) {
            List<String> out = new ArrayList<>();
            for (Object item : list) {
                if (item != null && !String.valueOf(item).isBlank()) {
                    out.add(String.valueOf(item).trim());
                }
            }
            return out;
        }
        return Collections.emptyList();
    }

    public record CompiledStage(String stepId, String stepType, String targetTable,
                                String sql, List<Object> params,
                                Map<String, String> hmacColSaltScopes) {
    }

    public record CompileResult(List<CompiledStage> stages,
                                List<ColumnSchema> finalColumns,
                                List<PipelinePreviewVO.StepError> errors,
                                List<String> orderWarnings) {

        public boolean hasErrors() {
            return errors != null && !errors.isEmpty();
        }

        public String finalTableName() {
            return stages.isEmpty() ? "__ed_stage_0" : stages.get(stages.size() - 1).targetTable();
        }
    }
}
