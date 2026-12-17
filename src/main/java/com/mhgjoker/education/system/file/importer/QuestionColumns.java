package com.mhgjoker.education.system.file.importer;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Vị trí các cột trong bảng nhập; nhận cả tiêu đề tiếng Anh của mẫu cũ lẫn tiêu đề tiếng Việt. */
record QuestionColumns(int question, int mark, int level, int correct, int image, List<Integer> answers) {
    private static final Pattern ANSWER = Pattern.compile("(?:answer|đáp án|phương án)\\s*([a-h]|[1-8])");

    static boolean isHeader(List<String> cells) {
        return cells.stream().anyMatch(cell -> "question".equals(key(cell)) || "câu hỏi".equals(key(cell)));
    }

    static QuestionColumns of(List<String> headers) {
        int question = -1, mark = -1, level = -1, correct = -1, image = -1;
        Map<Integer, Integer> answers = new TreeMap<>();
        for (int i = 0; i < headers.size(); i++) {
            String header = key(headers.get(i));
            switch (header) {
                case "question", "câu hỏi" -> question = i;
                case "mark", "điểm" -> mark = i;
                case "level", "mức độ", "độ khó" -> level = i;
                case "correct answer", "đáp án đúng" -> correct = i;
                case "image", "hình ảnh", "hình" -> image = i;
                default -> {
                    Matcher matcher = ANSWER.matcher(header);
                    if (matcher.matches()) {
                        char position = matcher.group(1).charAt(0);
                        answers.put(position >= 'a' ? position - 'a' : position - '1', i);
                    }
                }
            }
        }
        if (question < 0) throw new IllegalArgumentException("Thiếu cột bắt buộc: Question");
        if (correct < 0) throw new IllegalArgumentException("Thiếu cột bắt buộc: Correct Answer");
        if (answers.size() < 2) throw new IllegalArgumentException("Thiếu cột bắt buộc: Answer 1, Answer 2");
        return new QuestionColumns(question, mark, level, correct, image, List.copyOf(answers.values()));
    }

    private static String key(String value) {
        return value == null ? "" : value.replace('\u00A0', ' ').trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
