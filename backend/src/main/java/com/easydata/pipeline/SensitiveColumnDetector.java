package com.easydata.pipeline;

import com.easydata.vo.SensitiveWarningVO;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 敏感字段双维度自动探测器（字段名 + originColumn 血缘匹配 + 前 100 行采样正则 >= 30% 告警）
 * <p>严格遵守：改名不绕过敏感探测；已覆盖 MASK 规则的列不再重复告警</p>
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
public class SensitiveColumnDetector {

    private static final Pattern ID_CARD_REGEX = Pattern.compile(
            "^[1-9]\\d{5}(?:19|20)\\d{2}(?:0[1-9]|1[0-2])(?:0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]$");
    private static final Pattern PHONE_REGEX = Pattern.compile("^1[3-9]\\d{9}$");
    private static final Pattern EMAIL_REGEX = Pattern.compile("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$");
    private static final Pattern BANK_CARD_REGEX = Pattern.compile("^(?:62|4|5)[0-9]{14,18}$");

    private static final double SAMPLE_HIT_THRESHOLD = 0.30;

    private static final List<NameRule> NAME_RULES = List.of(
            new NameRule("ID_CARD", "身份证号", "ID_CARD",
                    List.of("id_card", "idcard", "sfzh", "cert_no", "certno", "zjhm", "identity_no", "ssn", "papmi_id")),
            new NameRule("PHONE", "手机号/联系电话", "PHONE",
                    List.of("phone", "mobile", "tel", "lxdh", "sjh", "cellphone", "contact_phone")),
            new NameRule("PATIENT_NAME", "患者/人员姓名", "PATIENT_NAME",
                    List.of("pat_name", "patient_name", "real_name", "brxm", "xm", "papmi_name", "full_name")),
            new NameRule("INPATIENT_NO", "住院号", "INPATIENT_NO",
                    List.of("zyh", "inpatient_no", "adm_no", "admission_no", "bah", "ip_no")),
            new NameRule("MEDICAL_RECORD_NO", "病历号", "MEDICAL_RECORD_NO",
                    List.of("blh", "mrn", "medical_record", "case_no", "papmi_no")),
            new NameRule("CARD_NO", "就诊卡号", "CARD_NO",
                    List.of("jzk", "card_no", "med_card", "health_card")),
            new NameRule("ADDRESS", "家庭住址", "ADDRESS",
                    List.of("address", "addr", "jtzz", "home_addr", "street")),
            new NameRule("BANK_CARD", "银行卡号", "BANK_CARD",
                    List.of("bank_card", "yhkh", "bank_account")),
            new NameRule("EMAIL", "电子邮箱", "EMAIL",
                    List.of("email", "mail_addr"))
    );

    /**
     * 对加工后列集合与样本行执行双维度敏感探测，返回未覆盖 MASK 的疑似敏感列告警列表
     */
    public List<SensitiveWarningVO> detect(List<ColumnSchema> columns, List<Map<String, Object>> sampleRows) {
        List<SensitiveWarningVO> warnings = new ArrayList<>();
        if (columns == null || columns.isEmpty()) {
            return warnings;
        }
        int sampleLimit = sampleRows == null ? 0 : Math.min(sampleRows.size(), 100);

        for (ColumnSchema col : columns) {
            if (col.isMasked()) {
                continue;
            }
            // 维度 1：字段名与 originColumn 血缘规则匹配（改名不可绕过）
            NameRule matchedByName = matchNameOrOrigin(col.getName(), col.getOriginColumn());

            // 维度 2：前 100 行非空样本内容正则扫描
            SampleMatch sampleMatch = scanSampleValues(col.getName(), sampleRows, sampleLimit);

            if (matchedByName != null || sampleMatch != null) {
                String type = sampleMatch != null ? sampleMatch.type : matchedByName.type;
                String preset = sampleMatch != null ? sampleMatch.preset : matchedByName.preset;
                Double hitRate = sampleMatch != null ? sampleMatch.hitRate : null;

                StringBuilder reason = new StringBuilder();
                if (matchedByName != null) {
                    boolean viaOrigin = !col.getName().equalsIgnoreCase(col.getOriginColumn());
                    reason.append("命中").append(matchedByName.label).append("命名规则");
                    if (viaOrigin) {
                        reason.append("（原始血缘列：").append(col.getOriginColumn()).append("）");
                    }
                }
                if (sampleMatch != null) {
                    if (!reason.isEmpty()) {
                        reason.append("；");
                    }
                    reason.append("样本正则命中 ").append(sampleMatch.label)
                            .append(" 比例 ").append(Math.round(sampleMatch.hitRate * 100)).append("%");
                }

                warnings.add(new SensitiveWarningVO(
                        col.getName(),
                        col.getOriginColumn(),
                        type,
                        preset,
                        reason.toString(),
                        hitRate
                ));
            }
        }
        return warnings;
    }

    private NameRule matchNameOrOrigin(String currentName, String originColumn) {
        String c = currentName == null ? "" : currentName.trim().toLowerCase();
        String o = originColumn == null ? "" : originColumn.trim().toLowerCase();
        for (NameRule rule : NAME_RULES) {
            for (String kw : rule.keywords) {
                if (matchesKeyword(c, kw) || matchesKeyword(o, kw)) {
                    return rule;
                }
            }
        }
        return null;
    }

    private boolean matchesKeyword(String name, String kw) {
        if (name.isEmpty()) {
            return false;
        }
        if (name.equals(kw)) {
            return true;
        }
        // 短缩写（如 xm/zyh/blh/jzk/tel）按完整词段边界匹配，避免误伤普通字段
        if (kw.length() <= 3) {
            return name.startsWith(kw + "_") || name.endsWith("_" + kw) || name.contains("_" + kw + "_");
        }
        return name.contains(kw);
    }

    private SampleMatch scanSampleValues(String colName, List<Map<String, Object>> rows, int limit) {
        if (rows == null || limit <= 0) {
            return null;
        }
        int nonEmpty = 0;
        int idCardHits = 0;
        int phoneHits = 0;
        int bankHits = 0;
        int emailHits = 0;

        for (int i = 0; i < limit; i++) {
            Map<String, Object> row = rows.get(i);
            if (row == null) {
                continue;
            }
            Object val = row.get(colName);
            if (val == null) {
                continue;
            }
            String s = String.valueOf(val).trim();
            if (s.isEmpty()) {
                continue;
            }
            nonEmpty++;
            if (ID_CARD_REGEX.matcher(s).matches()) {
                idCardHits++;
            } else if (PHONE_REGEX.matcher(s).matches()) {
                phoneHits++;
            } else if (BANK_CARD_REGEX.matcher(s).matches()) {
                bankHits++;
            } else if (EMAIL_REGEX.matcher(s).matches()) {
                emailHits++;
            }
        }
        if (nonEmpty == 0) {
            return null;
        }
        double idRate = (double) idCardHits / nonEmpty;
        if (idRate >= SAMPLE_HIT_THRESHOLD) {
            return new SampleMatch("ID_CARD", "18位身份证号", "ID_CARD", idRate);
        }
        double phoneRate = (double) phoneHits / nonEmpty;
        if (phoneRate >= SAMPLE_HIT_THRESHOLD) {
            return new SampleMatch("PHONE", "11位手机号", "PHONE", phoneRate);
        }
        double bankRate = (double) bankHits / nonEmpty;
        if (bankRate >= SAMPLE_HIT_THRESHOLD) {
            return new SampleMatch("BANK_CARD", "银行卡号", "BANK_CARD", bankRate);
        }
        double emailRate = (double) emailHits / nonEmpty;
        if (emailRate >= SAMPLE_HIT_THRESHOLD) {
            return new SampleMatch("EMAIL", "电子邮箱", "EMAIL", emailRate);
        }
        return null;
    }

    private record NameRule(String type, String label, String preset, List<String> keywords) {
    }

    private record SampleMatch(String type, String label, String preset, double hitRate) {
    }
}
