package com.mhgjoker.education.security.controller;

import com.mhgjoker.education.security.dto.request.LoginRequest;
import com.mhgjoker.education.security.dto.request.RefreshTokenRequest;
import com.mhgjoker.education.security.dto.request.StudentRegisterRequest;
import com.mhgjoker.education.security.dto.request.TeacherRegisterRequest;
import com.mhgjoker.education.security.service.AuthService;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/student-register")
    public ResponseEntity<?> studentRegister(@Valid @RequestBody StudentRegisterRequest request){
        var rs = authService.studentRegister(request);
        return ResponseEntity.status(HttpStatus.CREATED.value()).body(rs);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/teacher-register")
    public ResponseEntity<?> teacherRegister(@Valid @RequestBody TeacherRegisterRequest request){
        var rs = authService.teacherRegister(request);
        return ResponseEntity.status(HttpStatus.CREATED.value()).body(rs);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request){
        var rs = authService.login(request);
        return ResponseEntity.ok(rs);
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(@Valid @RequestBody RefreshTokenRequest request){
        return ResponseEntity.ok(authService.refresh(request));
    }
}
