package com.easydata.pipeline;

import com.easydata.vo.MaskPresetVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

/**
 * 医院 PII 脱敏预设清单、DuckDB 脱敏表达式编译及 Java 侧加盐 HMAC-SHA256 后处理器
 * <p>安全约定：平台 HMAC 密钥严禁拼入任何 DuckDB SQL 或归档日志中</p>
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
public class MaskPresetCatalog {

    private final String platformHmacSalt;

    public MaskPresetCatalog(
            @Value("${easydata.crypto.hmac-salt:EasyDataHospitalMaskHmacSalt2026!}") String platformHmacSalt) {
        this.platformHmacSalt = platformHmacSalt;
    }

    public List<MaskPresetVO> listPresets() {
        return List.of(
                new MaskPresetVO("PATIENT_NAME", "患者姓名", "身份标识", "张* / 欧阳**", "保留首字，其余字符掩码为 *"),
                new MaskPresetVO("ID_CARD", "身份证号", "身份标识", "110***********1234", "保留前 3 位与后 4 位"),
                new MaskPresetVO("PHONE", "手机号", "联系方式", "138****5678", "保留前 3 位与后 4 位"),
                new MaskPresetVO("INPATIENT_NO", "住院号", "医疗编号", "ZY****890", "保留前 2 位与后 3 位"),
                new MaskPresetVO("MEDICAL_RECORD_NO", "病历号", "医疗编号", "BL****890", "保留前 2 位与后 3 位"),
                new MaskPresetVO("CARD_NO", "就诊卡号", "医疗编号", "62****1234", "保留前 2 位与后 4 位"),
                new MaskPresetVO("ADDRESS", "家庭住址", "位置信息", "北京市朝阳区******", "保留前 6 个字符，隐藏详细门牌"),
                new MaskPresetVO("BANK_CARD", "银行卡号", "金融信息", "6222********1234", "保留前 4 位与后 4 位"),
                new MaskPresetVO("EMAIL", "电子邮箱", "联系方式", "a***@hospital.org", "保留首字符与域名"),
                new MaskPresetVO("HASH_SHA256", "加盐 SHA-256 哈希", "科研去标识化", "hmac_a1b2c3d4...", "Java 侧加盐 HMAC-SHA256 不可逆摘要，支持按工单/全局加盐"),
                new MaskPresetVO("CUSTOM_MASK", "自定义掩码", "自定义", "按配置前后保留", "自定义 keepHead / keepTail / maskChar"),
                new MaskPresetVO("REGEX_REPLACE", "正则替换", "自定义", "按正则替换", "使用 DuckDB regexp_replace 按正则脱敏"),
                new MaskPresetVO("NULL_OR_CONST", "置空或固定值", "自定义", "NULL / [已脱敏]", "替换为 NULL 或指定固定文本")
        );
    }

    public boolean isHmacPreset(String preset) {
        if (!StringUtils.hasText(preset)) {
            return false;
        }
        String p = preset.trim().toUpperCase();
        return "HASH_SHA256".equals(p) || "HMAC_SHA256".equals(p);
    }

    /**
     * 为非 HMAC 脱敏规则编译安全 DuckDB SQL 表达式（返回 SQL 表达式及需要绑定的参数）
     */
    public MaskSqlExpr compileDuckDbExpression(String quotedCol, Map<String, Object> rule) {
        String preset = rule.get("preset") == null ? "CUSTOM_MASK"
                : String.valueOf(rule.get("preset")).trim().toUpperCase();
        String sExpr = "CAST(" + quotedCol + " AS VARCHAR)";

        return switch (preset) {
            case "PATIENT_NAME" -> new MaskSqlExpr(
                    "CASE WHEN " + quotedCol + " IS NULL OR length(" + sExpr + ") = 0 THEN " + sExpr
                            + " WHEN length(" + sExpr + ") = 1 THEN '*' "
                            + " ELSE left(" + sExpr + ", 1) || repeat('*', length(" + sExpr + ") - 1) END",
                    List.of());
            case "ID_CARD", "PHONE", "MOBILE" -> buildKeepHeadTailExpr(quotedCol, sExpr, 3, 4, "*");
            case "INPATIENT_NO", "ADMISSION_NO", "MEDICAL_RECORD_NO" -> buildKeepHeadTailExpr(quotedCol, sExpr, 2, 3, "*");
            case "CARD_NO" -> buildKeepHeadTailExpr(quotedCol, sExpr, 2, 4, "*");
            case "BANK_CARD" -> buildKeepHeadTailExpr(quotedCol, sExpr, 4, 4, "*");
            case "ADDRESS" -> new MaskSqlExpr(
                    "CASE WHEN " + quotedCol + " IS NULL OR length(" + sExpr + ") = 0 THEN " + sExpr
                            + " WHEN length(" + sExpr + ") <= 6 THEN left(" + sExpr + ", 2) || '****' "
                            + " ELSE left(" + sExpr + ", 6) || '******' END",
                    List.of());
            case "EMAIL" -> new MaskSqlExpr(
                    "CASE WHEN " + quotedCol + " IS NULL OR instr(" + sExpr + ", '@') <= 1 THEN " + sExpr
                            + " ELSE left(" + sExpr + ", 1) || '***' || substring(" + sExpr + ", instr(" + sExpr + ", '@')) END",
                    List.of());
            case "CUSTOM_MASK" -> {
                int head = intVal(rule.get("keepHead"), 2);
                int tail = intVal(rule.get("keepTail"), 2);
                String maskChar = rule.get("maskChar") == null ? "*" : String.valueOf(rule.get("maskChar"));
                if (maskChar.isEmpty() || maskChar.length() > 2) {
                    maskChar = "*";
                }
                yield buildKeepHeadTailExpr(quotedCol, sExpr, Math.max(0, head), Math.max(0, tail), maskChar);
            }
            case "REGEX_REPLACE" -> {
                String pattern = rule.get("pattern") == null ? "" : String.valueOf(rule.get("pattern"));
                String replacement = rule.get("replacement") == null ? "***" : String.valueOf(rule.get("replacement"));
                yield new MaskSqlExpr(
                        "CASE WHEN " + quotedCol + " IS NULL THEN NULL ELSE regexp_replace(" + sExpr + ", ?, ?, 'g') END",
                        List.of(pattern, replacement));
            }
            case "NULL_OR_CONST" -> {
                Object constVal = rule.get("constValue");
                if (constVal == null || String.valueOf(constVal).isEmpty()) {
                    yield new MaskSqlExpr("CAST(NULL AS VARCHAR)", List.of());
                }
                yield new MaskSqlExpr("CAST(? AS VARCHAR)", List.of(String.valueOf(constVal)));
            }
            default -> buildKeepHeadTailExpr(quotedCol, sExpr, 1, 1, "*");
        };
    }

    /**
     * Java 侧加盐 HMAC-SHA256 脱敏（密钥仅存在于 JVM 内存，永不写入 DuckDB SQL 或归档日志）
     */
    public String computeSaltedHmac(Object rawValue, String saltScope, Long requestId) {
        if (rawValue == null) {
            return null;
        }
        String text = String.valueOf(rawValue);
        if (text.isEmpty()) {
            return "";
        }
        String scopeKey = "GLOBAL".equalsIgnoreCase(saltScope)
                ? platformHmacSalt + ":GLOBAL"
                : platformHmacSalt + ":REQ:" + (requestId != null ? requestId : 0L);
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(scopeKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(text.getBytes(StandardCharsets.UTF_8));
            // 输出前 16 字节（32 位十六进制）兼顾唯一性与表格可读性
            return HexFormat.of().formatHex(digest, 0, 16);
        } catch (Exception e) {
            throw new IllegalStateException("HMAC-SHA256 计算失败", e);
        }
    }

    /**
     * 用于归档二次遮蔽（无 archive:record:view_sensitive 权限时对敏感明文快照执行兜底遮蔽）
     */
    public String doubleMaskPlainValue(Object rawValue) {
        if (rawValue == null) {
            return null;
        }
        String s = String.valueOf(rawValue);
        if (s.length() <= 2) {
            return "**";
        }
        if (s.length() <= 6) {
            return s.charAt(0) + "***" + s.charAt(s.length() - 1);
        }
        return s.substring(0, 2) + "****" + s.substring(s.length() - 2);
    }

    private MaskSqlExpr buildKeepHeadTailExpr(String quotedCol, String sExpr, int head, int tail, String maskChar) {
        int minLen = head + tail;
        String safeChar = maskChar.replace("'", "''");
        String sql = "CASE WHEN " + quotedCol + " IS NULL OR length(" + sExpr + ") = 0 THEN " + sExpr
                + " WHEN length(" + sExpr + ") <= " + minLen + " THEN repeat('" + safeChar + "', length(" + sExpr + "))"
                + " ELSE "
                + (head > 0 ? "left(" + sExpr + ", " + head + ") || " : "")
                + "repeat('" + safeChar + "', length(" + sExpr + ") - " + minLen + ")"
                + (tail > 0 ? " || right(" + sExpr + ", " + tail + ")" : "")
                + " END";
        return new MaskSqlExpr(sql, List.of());
    }

    private int intVal(Object raw, int def) {
        if (raw instanceof Number n) {
            return n.intValue();
        }
        if (raw != null) {
            try {
                return Integer.parseInt(String.valueOf(raw).trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return def;
    }

    public record MaskSqlExpr(String expression, List<Object> params) {
    }
}
