package com.mhgjoker.education.security.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StudentRegisterRequest(@NotBlank @Size(max = 100) String username,
                                     @NotBlank @Email @Size(max = 255) String email,
                                     @NotBlank @Size(min = 8, max = 100) String password,
                                     Long schoolClassId,
                                     @NotBlank @Size(max = 255) String fullName,
                                     String gender,
                                     String dob,
                                     String phone,
                                     String parentPhone) {
}
