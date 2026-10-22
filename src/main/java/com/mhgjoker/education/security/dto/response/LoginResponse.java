package com.mhgjoker.education.security.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class LoginResponse {
    private Long id;
    private String token;
    private String refreshToken;
    private Long expiresIn;
    private String username;
    private String role;
}
