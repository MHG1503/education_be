package com.mhgjoker.education.system.dto.response.student;

import java.time.LocalDate;

public record StudentResponse(
        Long id,
        String code,
        String fullName,
        String gender,
        LocalDate dob,
        String phone,
        String parentPhone,
        Long classId,
        String classCode,
        String className,
        Long userId
) {
}
