package com.mhgjoker.education.system.dto.request.student;

import lombok.*;
import lombok.experimental.FieldDefaults;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AssignStudentClassRequest {

    @NotNull @Positive Long classId;

    @NotNull @Positive Long studentId;
}
