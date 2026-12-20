package com.easydata.sqlguard;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SQL 只读安全网关 4 道防线单元测试（含 InterSystems Caché 2016.2 箭头语法与 Fail-Closed 校验）
 *
 * @author wzq
 * @date 2026-12-20
 */
class ReadOnlySqlGuardTest {

    private ReadOnlySqlGuard guard;

    @BeforeEach
    void setUp() {
        guard = new ReadOnlySqlGuard();
    }

    @Test
    void shouldAllowValidSelectWithCommentsAndCteAndUnion() {
        String sql = "-- 查询用户\n"
                + "/* 多行注释 */\n"
                + "WITH active_users AS (SELECT id, username FROM sys_user WHERE status = 1) "
                + "SELECT id, username, 'DELETE; -- literal inside string' AS note FROM active_users "
                + "UNION ALL SELECT 0, 'guest', 'ok';";
        ReadOnlySqlGuard.ValidationResult res = guard.validateAndClean(sql, "MYSQL");
        assertTrue(res.getExecutableSql().contains("'DELETE; -- literal inside string'"));
        assertFalse(res.getExecutableSql().endsWith(";"));
    }

    @Test
    void shouldSupportCache2016ArrowSyntaxAndPercentIdentifiersWhilePreservingExecutableSql() {
        String cacheSql = "SELECT TOP 20 %ID, Name, Title, Company->Name AS CompanyName, "
                + "Spouse->Home->City AS SpouseCity "
                + "FROM Sample.Employee "
                + "WHERE %SQLUPPER(Name) LIKE '%A%' AND Company->Name <> 'a->b'";
        ReadOnlySqlGuard.ValidationResult res = guard.validateAndClean(cacheSql, "CACHE");

        // 下发给 Caché 执行的 SQL 必须保留原始 -> 与 %ID
        assertTrue(res.getExecutableSql().contains("Company->Name"));
        assertTrue(res.getExecutableSql().contains("Spouse->Home->City"));
        assertTrue(res.getExecutableSql().contains("%ID"));
        assertTrue(res.getExecutableSql().contains("'a->b'"));
        // AST 预处理后的 SQL 应使用占位符且不替换字符串字面量里的 'a->b'
        assertTrue(res.getAstSql().contains("__ed_arrow_"));
        assertTrue(res.getAstSql().contains("__ed_pct_"));
        assertTrue(res.getAstSql().contains("'a->b'"));
        assertFalse(res.getCachePlaceholders().isEmpty());
    }

    @Test
    void shouldBlockWriteDdlMultiStatementAndConditionalComments() {
        assertThrows(SqlBlockedException.class, () -> guard.validateAndClean("DELETE FROM sys_user", "MYSQL"));
        assertThrows(SqlBlockedException.class, () -> guard.validateAndClean("UPDATE sys_user SET status = 0", "MYSQL"));
        assertThrows(SqlBlockedException.class, () -> guard.validateAndClean("DROP TABLE sys_user", "MYSQL"));
        assertThrows(SqlBlockedException.class, () -> guard.validateAndClean("INSERT INTO sys_user(username) VALUES ('x')", "MYSQL"));
        assertThrows(SqlBlockedException.class, () -> guard.validateAndClean("TRUNCATE TABLE sys_user", "MYSQL"));
        assertThrows(SqlBlockedException.class, () -> guard.validateAndClean("SELECT 1; DROP TABLE sys_user", "MYSQL"));
        assertThrows(SqlBlockedException.class, () -> guard.validateAndClean("SELECT 1 /*!50000 UNION SELECT 2 */", "MYSQL"));
    }

    @Test
    void shouldBlockSelectIntoForUpdateDangerousFunctionsAndUnparseableSqlFailClosed() {
        assertThrows(SqlBlockedException.class, () -> guard.validateAndClean("SELECT * INTO tmp_t FROM sys_user", "SQLSERVER"));
        assertThrows(SqlBlockedException.class, () -> guard.validateAndClean("SELECT * FROM sys_user FOR UPDATE", "MYSQL"));
        assertThrows(SqlBlockedException.class, () -> guard.validateAndClean("SELECT SLEEP(5)", "MYSQL"));
        assertThrows(SqlBlockedException.class, () -> guard.validateAndClean("SELECT pg_sleep(5)", "POSTGRESQL"));
        assertThrows(SqlBlockedException.class, () -> guard.validateAndClean("SELECT LOAD_FILE('/etc/passwd')", "MYSQL"));
        assertThrows(SqlBlockedException.class, () -> guard.validateAndClean("SELECT * FROM sys_user INTO OUTFILE '/tmp/a'", "MYSQL"));
        // Fail-Closed：无法解析的私有或损坏语法必须拒绝
        SqlBlockedException ex = assertThrows(SqlBlockedException.class,
                () -> guard.validateAndClean("SELECT ??? INVALID SYNTAX ###", "CACHE"));
        assertEquals(403, ex.getCode());
    }
}
