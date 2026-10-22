package com.mhgjoker.education.system.dto.response.teacher;

public record TeacherResponse(
        Long id,
        String fullName,
        String email,
        String phone
) {
}