package com.mhgjoker.education.system.dto.response.question;

import java.util.List;

/** Một câu đọc được ở bước xem trước; ảnh trả dạng data URI vì chưa lưu vào kho. */
public record QuestionImportRowResponse(int index, int row, String content, String imageUrl, Integer mark, String level,
                                        List<Option> options, List<String> errors, List<String> warnings, boolean duplicate) {

    public record Option(String content, String imageUrl, boolean isCorrect) {
    }
}
