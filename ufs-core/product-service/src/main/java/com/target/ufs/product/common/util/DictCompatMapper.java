package com.target.ufs.product.common.util;

import java.util.HashMap;
import java.util.Map;

/**
 * 新旧字典码兼容映射（契约 §2 补充说明 3/4）。
 *
 * <p>只做展示与出口归一，不反向改库；旧读接口继续读旧码。</p>
 */
public final class DictCompatMapper {

    private DictCompatMapper() {
    }

    /** 旧生命周期阶段 → 新字典码。 */
    private static final Map<String, String> STAGE_LEGACY_TO_NEW = new HashMap<>();
    /** 新字典码 → 旧生命周期阶段（仅用于旧读接口投影）。 */
    private static final Map<String, String> STAGE_NEW_TO_LEGACY = new HashMap<>();
    /** 颜色 → theme 兜底。 */
    private static final Map<String, String> COLOR_TO_THEME = new HashMap<>();

    static {
        STAGE_LEGACY_TO_NEW.put("RESEARCH_PENDING", "RESEARCH_ADMISSION");
        STAGE_LEGACY_TO_NEW.put("ISSUE_PREPARING", "ISSUANCE_PREP");
        STAGE_LEGACY_TO_NEW.put("ON_SALE", "ISSUED");
        STAGE_LEGACY_TO_NEW.put("IN_FORCE", "ISSUED");
        STAGE_LEGACY_TO_NEW.put("TERMINATED", "TERMINATED");

        STAGE_NEW_TO_LEGACY.put("RESEARCH_ADMISSION", "RESEARCH_PENDING");
        STAGE_NEW_TO_LEGACY.put("ISSUANCE_PREP", "ISSUE_PREPARING");
        STAGE_NEW_TO_LEGACY.put("ISSUED", "ON_SALE");
        STAGE_NEW_TO_LEGACY.put("TERMINATED", "TERMINATED");

        COLOR_TO_THEME.put("#3E9C77", "success");
        COLOR_TO_THEME.put("#D0972A", "warning");
        COLOR_TO_THEME.put("#C62828", "danger");
        COLOR_TO_THEME.put("#5A9BD5", "info");
    }

    /** 生命周期阶段归一到新码；未知码原样返回。 */
    public static String stageToNew(String code) {
        if (code == null) {
            return null;
        }
        return STAGE_LEGACY_TO_NEW.getOrDefault(code, code);
    }

    /** 生命周期阶段投影回旧码；未知码原样返回。 */
    public static String stageToLegacy(String code) {
        if (code == null) {
            return null;
        }
        return STAGE_NEW_TO_LEGACY.getOrDefault(code, code);
    }

    /**
     * theme 兜底：优先 item_extra.theme，其次 color 映射，最后 default。
     */
    public static String themeOf(String theme, String color) {
        if (isValidTheme(theme)) {
            return theme;
        }
        if (color != null) {
            String mapped = COLOR_TO_THEME.get(color.trim().toUpperCase());
            if (mapped != null) {
                return mapped;
            }
        }
        return "default";
    }

    private static boolean isValidTheme(String theme) {
        if (theme == null) {
            return false;
        }
        return switch (theme) {
            case "default", "info", "success", "warning", "danger" -> true;
            default -> false;
        };
    }

    /** URGENCY 复用 CHANGE_LEVEL：NORMAL / IMPORTANT / URGENT。 */
    public static String normalizeUrgency(String urgency) {
        if (urgency == null || urgency.isBlank()) {
            return "NORMAL";
        }
        return switch (urgency.trim().toUpperCase()) {
            case "IMPORTANT", "URGENT" -> urgency.trim().toUpperCase();
            default -> "NORMAL";
        };
    }
}
