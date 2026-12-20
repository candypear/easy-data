package com.easydata.sqlguard;

import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.ExpressionVisitorAdapter;
import net.sf.jsqlparser.expression.Function;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.Statements;
import net.sf.jsqlparser.statement.select.FromItem;
import net.sf.jsqlparser.statement.select.Join;
import net.sf.jsqlparser.statement.select.OrderByElement;
import net.sf.jsqlparser.statement.select.ParenthesedSelect;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.SelectItem;
import net.sf.jsqlparser.statement.select.SetOperationList;
import net.sf.jsqlparser.statement.select.WithItem;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SQL 只读安全网关（纵深 4 道防线）：
 * 1. 状态机词法去注释、拦截 MySQL 条件注释 /*! ... * /、严格禁止多语句；
 * 2. InterSystems Caché 2016.2 箭头语法 (->) 与 %ID/%函数 非字符串区域可逆占位预处理；
 * 3. JSqlParser 5.4 AST 单条 SELECT/WITH 白名单（Fail-Closed）；
 * 4. 拦截 SELECT INTO / FOR UPDATE 锁表及高危函数黑名单。
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
public class ReadOnlySqlGuard {

    /** 高危函数黑名单（不区分大小写） */
    private static final Set<String> DANGEROUS_FUNCTIONS = Set.of(
            "SLEEP", "PG_SLEEP", "BENCHMARK", "LOAD_FILE", "XP_CMDSHELL",
            "OPENROWSET", "OPENDATASOURCE", "UTL_FILE", "DBMS_PIPE",
            "DBMS_LOCK", "DBMS_SCHEDULER", "PG_READ_FILE", "PG_WRITE_FILE",
            "PG_EXECUTE_SERVER_PROGRAM", "LO_IMPORT", "LO_EXPORT", "SYSTEM",
            "WAITFOR", "EXEC", "EXECUTE"
    );

    /** Caché 链式箭头引用正则：ADM_PAPMI_DR->PAPMI_No 或 a.b->c->d */
    private static final Pattern CACHE_ARROW_PATTERN = Pattern.compile(
            "\\b[A-Za-z_][A-Za-z0-9_]*(?:\\.[A-Za-z_][A-Za-z0-9_]*)*(?:\\s*->\\s*[A-Za-z_][A-Za-z0-9_]*)+");

    /** Caché %STARTSWITH 二元前缀匹配算子（AST 阶段映射为 LIKE，下发仍保留原语法） */
    private static final Pattern CACHE_STARTSWITH_PATTERN = Pattern.compile(
            "%STARTSWITH\\b",
            Pattern.CASE_INSENSITIVE);

    /** Caché %系统列/函数/Schema 正则：%ID, %EXACT, %SQLUPPER, %EXTERNAL, %Dictionary 等 */
    private static final Pattern CACHE_PERCENT_PATTERN = Pattern.compile(
            "%(?:ID|EXACT|SQLUPPER|INTERNAL|EXTERNAL|ALPHAUP|STRING|UPPER|TRUNCATE|PLUS|MINUS|ODBC|[A-Za-z][A-Za-z0-9_]*)\\b",
            Pattern.CASE_INSENSITIVE);

    /** 与 JSqlParser 关键字冲突的常见合法 Schema 前缀（如 Caché 内置 Sample.Employee），AST 阶段加双引号 */
    private static final Pattern KEYWORD_SCHEMA_PREFIX_PATTERN = Pattern.compile(
            "\\b(SAMPLE)(?=\\s*\\.)",
            Pattern.CASE_INSENSITIVE);

    /** 兜底锁表/导出文件关键词检测（仅扫描非字符串区域） */
    private static final Pattern FORBIDDEN_LOCK_OR_OUTFILE_PATTERN = Pattern.compile(
            "\\b(?:FOR\\s+UPDATE|FOR\\s+SHARE|LOCK\\s+IN\\s+SHARE\\s+MODE|INTO\\s+OUTFILE|INTO\\s+DUMPFILE)\\b",
            Pattern.CASE_INSENSITIVE);

    /**
     * 校验 SQL 必须为合法单条只读 SELECT/WITH 查询，返回用于实际执行的已清洗 SQL（保留原始 Caché 语法）
     *
     * @param rawSql 原始 SQL
     * @param dbType 数据源方言（CACHE/MYSQL/POSTGRESQL/ORACLE/SQLSERVER）
     * @return 校验结果（包含清洗后原始可执行 SQL 与占位映射信息）
     */
    public ValidationResult validateAndClean(String rawSql, String dbType) {
        if (!StringUtils.hasText(rawSql)) {
            throw new SqlBlockedException("SQL 语句不能为空");
        }
        // 1. 状态机词法清洗：剥离注释、拦截条件注释、禁止多语句
        String cleanedSql = stripCommentsAndCheckSingleStatement(rawSql);
        if (!StringUtils.hasText(cleanedSql)) {
            throw new SqlBlockedException("剥离注释后无有效可执行 SQL");
        }

        // 兜底检查非字符串区域的 FOR UPDATE / INTO OUTFILE / INTO DUMPFILE
        checkForbiddenKeywordsOutsideStrings(cleanedSql);

        // 2. Caché 2016.2 方言可逆占位预处理（仅用于 AST 校验；真正下发执行的是 cleanedSql）
        String sqlForAst = cleanedSql;
        Map<String, String> placeholders = new LinkedHashMap<>();
        if ("CACHE".equalsIgnoreCase(dbType)) {
            sqlForAst = preprocessCacheSyntax(cleanedSql, placeholders);
        }

        // 3. JSqlParser 5.4 AST 白名单校验（Fail-Closed：解析失败一律拒绝）
        Statements statements;
        try {
            statements = CCJSqlParserUtil.parseStatements(sqlForAst);
        } catch (Exception e) {
            throw new SqlBlockedException("SQL 语法解析失败，出于只读安全策略已拒绝执行（Fail-Closed）："
                    + summarizeParseError(e));
        }

        if (statements == null || statements.size() != 1) {
            throw new SqlBlockedException("严禁一次执行多条 SQL 语句，仅允许单条 SELECT 查询");
        }

        Statement stmt = statements.get(0);
        if (!(stmt instanceof Select select)) {
            throw new SqlBlockedException("只读安全网关仅允许 SELECT / WITH 查询语句，已拦截写操作或管理语句："
                    + stmt.getClass().getSimpleName());
        }

        // 4. 深度遍历 Select AST：拒绝 SELECT INTO、FOR UPDATE 锁表与高危函数
        inspectSelect(select);

        return new ValidationResult(cleanedSql, sqlForAst, placeholders);
    }

    /**
     * 词法状态机：安全剥离 -- 与 /* * / 注释，拦截 /*! 条件注释，拒绝非末尾分号（多语句）
     */
    String stripCommentsAndCheckSingleStatement(String sql) {
        StringBuilder out = new StringBuilder(sql.length());
        int len = sql.length();
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inBacktick = false;
        boolean seenSemicolon = false;

        int i = 0;
        while (i < len) {
            char c = sql.charAt(i);
            char next = (i + 1 < len) ? sql.charAt(i + 1) : '\0';

            if (inSingle) {
                out.append(c);
                if (c == '\'' && next == '\'') {
                    out.append(next);
                    i += 2;
                    continue;
                }
                if (c == '\\' && next != '\0') {
                    out.append(next);
                    i += 2;
                    continue;
                }
                if (c == '\'') {
                    inSingle = false;
                }
                i++;
                continue;
            }
            if (inDouble) {
                out.append(c);
                if (c == '"' && next == '"') {
                    out.append(next);
                    i += 2;
                    continue;
                }
                if (c == '"') {
                    inDouble = false;
                }
                i++;
                continue;
            }
            if (inBacktick) {
                out.append(c);
                if (c == '`') {
                    inBacktick = false;
                }
                i++;
                continue;
            }

            // 单行注释 --
            if (c == '-' && next == '-') {
                i += 2;
                while (i < len && sql.charAt(i) != '\n' && sql.charAt(i) != '\r') {
                    i++;
                }
                out.append(' ');
                continue;
            }

            // 块注释 /* ... */ 及 MySQL 条件注释 /*! ... */
            if (c == '/' && next == '*') {
                if (i + 2 < len && sql.charAt(i + 2) == '!') {
                    throw new SqlBlockedException("严禁使用可执行条件注释（/*!...*/）绕过安全检查");
                }
                int closeIdx = sql.indexOf("*/", i + 2);
                if (closeIdx < 0) {
                    throw new SqlBlockedException("存在未闭合的块注释 /*");
                }
                i = closeIdx + 2;
                out.append(' ');
                continue;
            }

            // 若之前已出现分号，其后若再出现任何非空白字符，判定为多语句注入！
            if (seenSemicolon && !Character.isWhitespace(c)) {
                throw new SqlBlockedException("检测到多语句分号分隔，只读网关严禁一次执行多条 SQL");
            }

            if (c == '\'') {
                inSingle = true;
                out.append(c);
                i++;
                continue;
            }
            if (c == '"') {
                inDouble = true;
                out.append(c);
                i++;
                continue;
            }
            if (c == '`') {
                inBacktick = true;
                out.append(c);
                i++;
                continue;
            }
            if (c == ';') {
                seenSemicolon = true;
                i++;
                continue;
            }

            out.append(c);
            i++;
        }

        if (inSingle || inDouble || inBacktick) {
            throw new SqlBlockedException("存在未闭合的字符串或标识符引号");
        }
        return out.toString().trim();
    }

    /**
     * 仅对非字符串字面量区域应用 InterSystems Caché 2016.2 可逆占位预处理
     */
    String preprocessCacheSyntax(String cleanedSql, Map<String, String> placeholders) {
        StringBuilder out = new StringBuilder(cleanedSql.length());
        StringBuilder codeSegment = new StringBuilder();
        int len = cleanedSql.length();
        boolean inSingle = false;
        boolean inDouble = false;

        for (int i = 0; i < len; i++) {
            char c = cleanedSql.charAt(i);
            char next = (i + 1 < len) ? cleanedSql.charAt(i + 1) : '\0';

            if (inSingle) {
                out.append(c);
                if (c == '\'' && next == '\'') {
                    out.append(next);
                    i++;
                } else if (c == '\\' && next != '\0') {
                    out.append(next);
                    i++;
                } else if (c == '\'') {
                    inSingle = false;
                }
            } else if (inDouble) {
                out.append(c);
                if (c == '"' && next == '"') {
                    out.append(next);
                    i++;
                } else if (c == '"') {
                    inDouble = false;
                }
            } else if (c == '\'' || c == '"') {
                flushCacheSegment(codeSegment, out, placeholders);
                if (c == '\'') {
                    inSingle = true;
                } else {
                    inDouble = true;
                }
                out.append(c);
            } else {
                codeSegment.append(c);
            }
        }
        flushCacheSegment(codeSegment, out, placeholders);
        return out.toString();
    }

    private void flushCacheSegment(StringBuilder segment, StringBuilder out, Map<String, String> placeholders) {
        if (segment.isEmpty()) {
            return;
        }
        String text = segment.toString();
        segment.setLength(0);

        // 先替换链式箭头引用 a->b->c
        Matcher arrowMatcher = CACHE_ARROW_PATTERN.matcher(text);
        StringBuffer sb1 = new StringBuffer();
        while (arrowMatcher.find()) {
            String original = arrowMatcher.group();
            String token = "__ed_arrow_" + placeholders.size() + "__";
            placeholders.put(token, original);
            arrowMatcher.appendReplacement(sb1, Matcher.quoteReplacement(token));
        }
        arrowMatcher.appendTail(sb1);

        // 再替换 %STARTSWITH 二元操作符为 AST 等价 LIKE
        Matcher swMatcher = CACHE_STARTSWITH_PATTERN.matcher(sb1.toString());
        StringBuffer sb2 = new StringBuffer();
        while (swMatcher.find()) {
            placeholders.put("LIKE#" + placeholders.size(), swMatcher.group());
            swMatcher.appendReplacement(sb2, "LIKE");
        }
        swMatcher.appendTail(sb2);

        // 再替换 %ID / %SQLUPPER / %Dictionary 等系统标识符
        Matcher pctMatcher = CACHE_PERCENT_PATTERN.matcher(sb2.toString());
        StringBuffer sb3 = new StringBuffer();
        while (pctMatcher.find()) {
            String original = pctMatcher.group();
            String token = "__ed_pct_" + placeholders.size() + "__";
            placeholders.put(token, original);
            pctMatcher.appendReplacement(sb3, Matcher.quoteReplacement(token));
        }
        pctMatcher.appendTail(sb3);

        // 对与 JSqlParser 关键字冲突的 Schema 前缀（如 Sample.Employee）仅在 AST 阶段加引号
        Matcher schemaMatcher = KEYWORD_SCHEMA_PREFIX_PATTERN.matcher(sb3.toString());
        StringBuffer sb4 = new StringBuffer();
        while (schemaMatcher.find()) {
            String original = schemaMatcher.group(1);
            placeholders.put("\"" + original + "\"#" + placeholders.size(), original);
            schemaMatcher.appendReplacement(sb4, Matcher.quoteReplacement("\"" + original + "\""));
        }
        schemaMatcher.appendTail(sb4);

        out.append(sb4);
    }

    private void checkForbiddenKeywordsOutsideStrings(String cleanedSql) {
        StringBuilder codeOnly = new StringBuilder(cleanedSql.length());
        boolean inSingle = false;
        boolean inDouble = false;
        for (int i = 0; i < cleanedSql.length(); i++) {
            char c = cleanedSql.charAt(i);
            char next = (i + 1 < cleanedSql.length()) ? cleanedSql.charAt(i + 1) : '\0';
            if (inSingle) {
                if (c == '\'' && next == '\'') {
                    i++;
                } else if (c == '\\' && next != '\0') {
                    i++;
                } else if (c == '\'') {
                    inSingle = false;
                }
            } else if (inDouble) {
                if (c == '"' && next == '"') {
                    i++;
                } else if (c == '"') {
                    inDouble = false;
                }
            } else if (c == '\'') {
                inSingle = true;
                codeOnly.append(' ');
            } else if (c == '"') {
                inDouble = true;
                codeOnly.append(' ');
            } else {
                codeOnly.append(c);
            }
        }
        Matcher m = FORBIDDEN_LOCK_OR_OUTFILE_PATTERN.matcher(codeOnly.toString());
        if (m.find()) {
            throw new SqlBlockedException("只读安全网关已拦截锁表或导出文件子句：" + m.group());
        }
    }

    private void inspectSelect(Select select) {
        if (select == null) {
            return;
        }
        if (select.getForClause() != null || select.isSkipLocked()) {
            throw new SqlBlockedException("只读安全网关禁止使用 FOR UPDATE / 锁表子句");
        }
        List<WithItem<?>> withItems = select.getWithItemsList();
        if (withItems != null) {
            for (WithItem<?> wi : withItems) {
                if (wi.getSelect() != null) {
                    inspectSelect(wi.getSelect());
                }
            }
        }
        if (select instanceof PlainSelect plainSelect) {
            inspectPlainSelect(plainSelect);
        } else if (select instanceof SetOperationList setOp) {
            if (setOp.getSelects() != null) {
                for (Select sub : setOp.getSelects()) {
                    inspectSelect(sub);
                }
            }
        } else if (select instanceof ParenthesedSelect parenSelect) {
            inspectSelect(parenSelect.getSelect());
        } else {
            throw new SqlBlockedException("不支持的查询结构，已按 Fail-Closed 策略拦截："
                    + select.getClass().getSimpleName());
        }
    }

    private void inspectPlainSelect(PlainSelect ps) {
        if ((ps.getIntoTables() != null && !ps.getIntoTables().isEmpty())
                || ps.getIntoTempTable() != null
                || ps.getMySqlSelectIntoClause() != null) {
            throw new SqlBlockedException("只读安全网关禁止使用 SELECT ... INTO 建表或写变量语句");
        }
        if (ps.getForUpdateTable() != null || ps.getForClause() != null) {
            throw new SqlBlockedException("只读安全网关禁止使用 FOR UPDATE 锁表语句");
        }

        ExpressionSafetyVisitor exprVisitor = new ExpressionSafetyVisitor();
        if (ps.getSelectItems() != null) {
            for (SelectItem<?> item : ps.getSelectItems()) {
                if (item.getExpression() != null) {
                    item.getExpression().accept(exprVisitor);
                }
            }
        }
        inspectFromItem(ps.getFromItem());
        if (ps.getJoins() != null) {
            for (Join join : ps.getJoins()) {
                inspectFromItem(join.getFromItem());
                if (join.getOnExpressions() != null) {
                    for (Expression onExpr : join.getOnExpressions()) {
                        if (onExpr != null) {
                            onExpr.accept(exprVisitor);
                        }
                    }
                }
            }
        }
        if (ps.getWhere() != null) {
            ps.getWhere().accept(exprVisitor);
        }
        if (ps.getHaving() != null) {
            ps.getHaving().accept(exprVisitor);
        }
        if (ps.getOrderByElements() != null) {
            for (OrderByElement ob : ps.getOrderByElements()) {
                if (ob.getExpression() != null) {
                    ob.getExpression().accept(exprVisitor);
                }
            }
        }
    }

    private void inspectFromItem(FromItem fromItem) {
        if (fromItem instanceof Select subSelect) {
            inspectSelect(subSelect);
        }
    }

    private String summarizeParseError(Exception e) {
        String msg = e.getMessage();
        if (!StringUtils.hasText(msg)) {
            return "无法识别的 SQL 语法";
        }
        int nl = msg.indexOf('\n');
        String firstLine = nl > 0 ? msg.substring(0, nl) : msg;
        return firstLine.length() > 160 ? firstLine.substring(0, 160) : firstLine;
    }

    /**
     * AST 表达式安全遍历器（递归检查函数黑名单与嵌套子查询）
     */
    private class ExpressionSafetyVisitor extends ExpressionVisitorAdapter<Void> {

        @Override
        public <S> Void visit(Function function, S context) {
            String rawName = function.getName();
            if (StringUtils.hasText(rawName)) {
                String cleanName = rawName.trim().toUpperCase();
                int dotIdx = cleanName.lastIndexOf('.');
                if (dotIdx >= 0 && dotIdx < cleanName.length() - 1) {
                    cleanName = cleanName.substring(dotIdx + 1);
                }
                if (DANGEROUS_FUNCTIONS.contains(cleanName)) {
                    throw new SqlBlockedException("只读安全网关已拦截高危函数调用：" + rawName);
                }
            }
            return super.visit(function, context);
        }

        @Override
        public <S> Void visit(ParenthesedSelect select, S context) {
            inspectSelect(select);
            return null;
        }
    }

    /**
     * SQL 只读校验结果
     */
    public static class ValidationResult {

        private final String executableSql;
        private final String astSql;
        private final Map<String, String> cachePlaceholders;

        public ValidationResult(String executableSql, String astSql, Map<String, String> cachePlaceholders) {
            this.executableSql = executableSql;
            this.astSql = astSql;
            this.cachePlaceholders = cachePlaceholders;
        }

        public String getExecutableSql() {
            return executableSql;
        }

        public String getAstSql() {
            return astSql;
        }

        public Map<String, String> getCachePlaceholders() {
            return cachePlaceholders;
        }
    }
}
