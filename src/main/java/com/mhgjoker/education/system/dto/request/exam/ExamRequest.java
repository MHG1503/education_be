package com.mhgjoker.education.system.dto.request.exam;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;
import lombok.experimental.FieldDefaults;
import java.util.Set;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PUBLIC)
public class ExamRequest {

     Long id;

     @NotBlank(message = "Tiêu đề bài thi không được để trống")
     String title;

     String description;

     @Pattern(regexp = "^$|^\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}$", message = "Thời gian phải có định dạng yyyy-MM-dd HH:mm")
     String time;

     @PositiveOrZero(message = "Tổng điểm không được âm")
     Double totalMarks;

     @NotNull(message = "Thời lượng làm bài không được để trống")
     @Positive(message = "Thời lượng làm bài phải lớn hơn 0")
     Integer durationMinutes;

     Boolean isPublished;

     @NotNull(message = "Khối lớp không được để trống")
     Long gradeId;

     @NotNull(message = "Môn học không được để trống")
     Long subjectId;

     @NotNull(message = "Lớp nhận đề không được để trống")
     Long classId;

     Set<Long> questionIds;
}
