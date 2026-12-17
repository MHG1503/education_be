package com.mhgjoker.education.system.file.importer;

/** Đổi chỉ số trên/dưới sang ký tự Unicode nếu có, nếu không thì sang LaTeX. */
final class ScriptText {
    private static final String PLAIN = "0123456789+-−()n";
    private static final String SUPER = "⁰¹²³⁴⁵⁶⁷⁸⁹⁺⁻⁻⁽⁾ⁿ";
    private static final String SUB = "₀₁₂₃₄₅₆₇₈₉₊₋₋₍₎ₙ";

    private ScriptText() {
    }

    static String superscript(String value) {
        return convert(value, SUPER, "^");
    }

    static String subscript(String value) {
        return convert(value, SUB, "_");
    }

    private static String convert(String value, String target, String operator) {
        if (value.isBlank()) return value;
        StringBuilder result = new StringBuilder();
        for (char c : value.toCharArray()) {
            int index = PLAIN.indexOf(c);
            if (index < 0) return "${}" + operator + "{" + value.trim().replace("$", "") + "}$";
            result.append(target.charAt(index));
        }
        return result.toString();
    }
}
