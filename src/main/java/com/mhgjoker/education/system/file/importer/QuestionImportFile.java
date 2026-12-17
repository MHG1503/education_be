package com.mhgjoker.education.system.file.importer;

import com.mhgjoker.education.system.common.LevelConst;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Quy ước giá trị dùng chung cho file Excel và Word. */
final class QuestionImportFile {

    private QuestionImportFile() {
    }

    static Set<String> parseCorrectAnswers(String value) {
        if (!StringUtils.hasText(value)) return Set.of();
        Set<String> answers = new HashSet<>();
        for (String item : value.split("[,;\\s]+")) {
            String normalized = item.trim().toUpperCase(Locale.ROOT);
            if (normalized.matches("[A-Z]")) normalized = String.valueOf(normalized.charAt(0) - 'A' + 1);
            if (normalized.matches("\\d+")) answers.add(normalized);
        }
        return answers;
    }

    static String normalizeLevel(String value) {
        String level = levelOf(value);
        return level == null ? LevelConst.MEDIUM : level;
    }

    static boolean isKnownLevel(String value) {
        return levelOf(value) != null;
    }

    private static String levelOf(String value) {
        if (!StringUtils.hasText(value)) return null;
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "easy", "dễ", "de", "nb", "nhận biết" -> LevelConst.EASY;
            case "medium", "trung bình", "trung binh", "th", "thông hiểu" -> LevelConst.MEDIUM;
            case "hard", "khó", "kho", "vd", "vdc", "vận dụng", "vận dụng cao" -> LevelConst.HARD;
            default -> null;
        };
    }
}
