package com.mhgjoker.education.system.dto.request.student;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RemoveStudentFromClassRequest {

    Long classId;

    Long studentId;
}
