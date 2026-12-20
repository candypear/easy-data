package com.easydata.workflow;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 白名单结构化条件规则求值器（严禁任何脚本引擎 / SpEL / Groovy / JS）
 * <p>支持逻辑：AND / OR</p>
 * <p>支持操作符：EQ / NEQ / IN / NOT_IN / CONTAINS / IS_EMPTY / NOT_EMPTY</p>
 *
 * @author wzq
 * @date 2026-12-20
 */
public final class ConditionRuleEvaluator {

    public static final Set<String> SUPPORTED_OPS = Set.of(
            "EQ", "NEQ", "IN", "NOT_IN", "CONTAINS", "IS_EMPTY", "NOT_EMPTY"
    );

    private ConditionRuleEvaluator() {
    }

    /**
     * 对 CONDITION 节点的 config 规则进行安全求值
     *
     * @param config     条件节点配置（含 logic 和 rules）
     * @param formValues 当前工单表单值映射
     * @return 是否命中
     */
    @SuppressWarnings("unchecked")
    public static boolean evaluate(Map<String, Object> config, Map<String, Object> formValues) {
        if (config == null || config.isEmpty()) {
            return false;
        }
        Object rawRules = config.get("rules");
        if (!(rawRules instanceof List<?> rules) || rules.isEmpty()) {
            return false;
        }
        String logic = config.get("logic") == null ? "AND" : String.valueOf(config.get("logic")).trim().toUpperCase();
        boolean isOr = "OR".equals(logic);

        Map<String, Object> safeForm = formValues != null ? formValues : Map.of();

        for (Object item : rules) {
            if (!(item instanceof Map<?, ?> ruleMap)) {
                continue;
            }
            boolean matched = evaluateSingleRule((Map<String, Object>) ruleMap, safeForm);
            if (isOr && matched) {
                return true;
            }
            if (!isOr && !matched) {
                return false;
            }
        }
        return !isOr;
    }

    private static boolean evaluateSingleRule(Map<String, Object> rule, Map<String, Object> formValues) {
        Object fieldObj = rule.get("field");
        Object opObj = rule.get("op");
        if (fieldObj == null || opObj == null) {
            return false;
        }
        String field = String.valueOf(fieldObj).trim();
        String op = String.valueOf(opObj).trim().toUpperCase();
        Object expected = rule.get("value");
        Object actual = formValues.get(field);

        return switch (op) {
            case "EQ" -> valueEquals(actual, expected);
            case "NEQ" -> !valueEquals(actual, expected);
            case "IN" -> valueIn(actual, expected);
            case "NOT_IN" -> !valueIn(actual, expected);
            case "CONTAINS" -> valueContains(actual, expected);
            case "IS_EMPTY" -> isEmpty(actual);
            case "NOT_EMPTY" -> !isEmpty(actual);
            default -> false;
        };
    }

    private static boolean isEmpty(Object value) {
        if (value == null) {
            return true;
        }
        if (value instanceof String s) {
            return s.trim().isEmpty();
        }
        if (value instanceof Collection<?> c) {
            return c.isEmpty();
        }
        if (value instanceof Map<?, ?> m) {
            return m.isEmpty();
        }
        return false;
    }

    private static boolean valueEquals(Object actual, Object expected) {
        if (actual == null && expected == null) {
            return true;
        }
        if (actual == null || expected == null) {
            return false;
        }
        return normalize(actual).equalsIgnoreCase(normalize(expected));
    }

    private static boolean valueIn(Object actual, Object expected) {
        if (actual == null || expected == null) {
            return false;
        }
        if (expected instanceof Collection<?> expectedList) {
            if (actual instanceof Collection<?> actualList) {
                for (Object a : actualList) {
                    if (containsNormalized(expectedList, a)) {
                        return true;
                    }
                }
                return false;
            }
            return containsNormalized(expectedList, actual);
        }
        // 兼容逗号分隔字符串配置
        String[] parts = String.valueOf(expected).split(",");
        String normActual = normalize(actual);
        for (String part : parts) {
            if (normActual.equalsIgnoreCase(part.trim())) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsNormalized(Collection<?> list, Object target) {
        String normTarget = normalize(target);
        for (Object item : list) {
            if (item != null && normTarget.equalsIgnoreCase(normalize(item))) {
                return true;
            }
        }
        return false;
    }

    private static boolean valueContains(Object actual, Object expected) {
        if (actual == null || expected == null) {
            return false;
        }
        if (actual instanceof Collection<?> actualList) {
            return containsNormalized(actualList, expected);
        }
        return normalize(actual).toLowerCase().contains(normalize(expected).toLowerCase());
    }

    private static String normalize(Object val) {
        if (val instanceof Number n) {
            double d = n.doubleValue();
            if (d == Math.rint(d)) {
                return String.valueOf(n.longValue());
            }
        }
        return String.valueOf(val).trim();
    }
}
