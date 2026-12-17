package com.mhgjoker.education.system.common;

public final class LevelConst {

    public static final String EASY = "easy";
    public static final String MEDIUM = "medium";
    public static final String HARD = "hard";

    /** Nhãn tiếng Việt từng được lưu trực tiếp trong dữ liệu cũ, dùng để lọc tương thích. */
    public static String labelOf(String level) {
        if (level == null) return null;
        return switch (level.toLowerCase()) {
            case EASY -> "Dễ";
            case MEDIUM -> "Trung bình";
            case HARD -> "Khó";
            default -> level;
        };
    }
}
