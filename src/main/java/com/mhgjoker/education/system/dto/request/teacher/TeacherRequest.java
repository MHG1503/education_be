package com.mhgjoker.education.system.dto.request.teacher;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record TeacherRequest(Long id, @NotBlank String fullName, @NotBlank @Email String email, String phone) {
}
