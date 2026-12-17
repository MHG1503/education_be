package com.mhgjoker.education.system.file.importer;

import lombok.Getter;
import lombok.Setter;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Một câu đọc được từ file, kèm lỗi (không nhập được) và lưu ý (vẫn nhập được) để người dùng xem trước. */
@Getter
@Setter
public class ImportedQuestion {
    static final int MAX_CONTENT = 2000;
    static final int MAX_OPTION = 255;
    static final int MAX_OPTIONS = 8;

    /** Số dòng trong Excel/bảng Word, hoặc số thứ tự câu trong file Word soạn tự do. */
    private final int row;
    private String content;
    private ImportedImage image;
    private Integer mark = 1;
    private String level;
    private final List<Option> options = new ArrayList<>();
    private final Set<String> errors = new LinkedHashSet<>();
    private final Set<String> warnings = new LinkedHashSet<>();

    public ImportedQuestion(int row) {
        this.row = row;
    }

    public record Option(String content, boolean correct, ImportedImage image) {
        boolean isBlank() {
            return !StringUtils.hasText(content) && image == null;
        }
    }

    void setMarkFrom(String value) {
        if (!StringUtils.hasText(value)) return;
        try {
            int parsed = Integer.parseInt(value.trim());
            if (parsed >= 1) {
                mark = parsed;
                return;
            }
        } catch (NumberFormatException ignored) {
            // rơi xuống lưu ý bên dưới
        }
        warnings.add("Điểm \"" + value.trim() + "\" không phải số nguyên từ 1, sẽ dùng 1 điểm.");
    }

    void setLevelFrom(String value) {
        level = QuestionImportFile.normalizeLevel(value);
        if (StringUtils.hasText(value) && !QuestionImportFile.isKnownLevel(value)) {
            warnings.add("Mức độ \"" + value.trim() + "\" không rõ, sẽ dùng Trung bình.");
        }
    }

    /** Ghép phương án với đáp án đúng; vị trí tính theo cột gốc nên ô trống ở giữa không làm lệch đáp án. */
    void setOptions(List<Option> columns, Set<String> correct) {
        Set<String> missing = new HashSet<>(correct);
        for (int i = 0; i < columns.size(); i++) {
            Option column = columns.get(i);
            if (column.isBlank()) continue;
            boolean isCorrect = missing.remove(String.valueOf(i + 1));
            options.add(new Option(column.content() == null ? "" : column.content(), isCorrect, column.image()));
        }
        if (!missing.isEmpty()) errors.add("Đáp án đúng trỏ tới phương án không có nội dung.");
    }

    void validate() {
        if (!StringUtils.hasText(content)) errors.add("Thiếu nội dung câu hỏi.");
        else if (content.length() > MAX_CONTENT) {
            errors.add("Nội dung dài " + content.length() + " ký tự, tối đa " + MAX_CONTENT + ".");
        }
        if (options.size() < 2) errors.add("Cần ít nhất 2 phương án trả lời.");
        if (options.size() > MAX_OPTIONS) errors.add("Tối đa " + MAX_OPTIONS + " phương án trả lời.");
        if (options.stream().noneMatch(Option::correct)) errors.add("Chưa có đáp án đúng.");
        Set<String> seen = new HashSet<>();
        for (Option option : options) {
            if (option.content().length() > MAX_OPTION) {
                errors.add("Có phương án dài " + option.content().length() + " ký tự, tối đa " + MAX_OPTION + ".");
            }
            if (option.image() == null && !seen.add(option.content().trim())) warnings.add("Có phương án bị trùng nhau.");
        }
    }

    public boolean isValid() {
        return errors.isEmpty();
    }
}
