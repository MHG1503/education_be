package com.mhgjoker.education.security.dto.request;

public record TeacherRegisterRequest(String username,
                                     String fullName,
                                     String phone,
                                     String email,
                                     String password) {
}
