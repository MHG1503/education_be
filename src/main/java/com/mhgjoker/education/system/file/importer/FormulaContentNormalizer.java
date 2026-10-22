package com.mhgjoker.education.system.file.importer;

import org.springframework.util.StringUtils;

public final class FormulaContentNormalizer {

    private FormulaContentNormalizer() {
    }

    public static String normalize(String content) {
        if (!StringUtils.hasText(content)) {
            return content;
        }

        String trimmed = content.trim();
        if (hasMathDelimiter(trimmed)) {
            return trimmed;
        }
        if (trimmed.regionMatches(true, 0, "latex:", 0, 6)) {
            return "$$" + trimmed.substring(6).trim() + "$$";
        }
        if (trimmed.regionMatches(true, 0, "chem:", 0, 5)) {
            return "$$\\ce{" + trimmed.substring(5).trim() + "}$$";
        }
        if (trimmed.startsWith("\\")) {
            return "$$" + trimmed + "$$";
        }
        return trimmed;
    }

    private static boolean hasMathDelimiter(String content) {
        return content.contains("$$") || content.contains("\\(") || content.contains("\\[")
                || content.matches(".*(^|[^$])\\$[^$].*\\$.*");
    }
}
