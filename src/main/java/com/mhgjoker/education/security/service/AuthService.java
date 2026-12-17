package com.mhgjoker.education.security.service;

import com.mhgjoker.education.security.common.constants.SecurityConstants;
import com.mhgjoker.education.security.common.utils.JwtTokenUtils;
import com.mhgjoker.education.security.dto.request.LoginRequest;
import com.mhgjoker.education.security.dto.request.RefreshTokenRequest;
import com.mhgjoker.education.security.dto.request.StudentRegisterRequest;
import com.mhgjoker.education.security.dto.request.TeacherRegisterRequest;
import com.mhgjoker.education.security.dto.response.LoginResponse;
import com.mhgjoker.education.security.dto.response.RegisterResponse;
import com.mhgjoker.education.security.model.JwtUser;
import com.mhgjoker.education.system.entity.*;
import com.mhgjoker.education.system.repository.*;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final TeacherRepository teacherRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final StudentRepository studentRepository;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenUtils jwtTokenUtils;

    @Transactional
    public RegisterResponse studentRegister(StudentRegisterRequest request){
        RoleEntity role = roleRepository
                .findByName("STUDENT")
                .orElseThrow(() -> new RuntimeException("khong tim thay thong tin role"));

        Optional<UserEntity> userOptional = userRepository.findByEmail(request.email());
        UserEntity user = null;

        if(userOptional.isPresent()){
            user = userOptional.get();
            if(user.getUsername().equals(request.username())){
                throw new IllegalStateException("Email và tên đăng nhập đã được sử dụng");
            }

            throw new IllegalStateException("Email đã được sử dụng");
        }else{
            user = UserEntity
                    .builder()
                    .email(request.email())
                    .password(passwordEncoder.encode(request.password()))
                    .username(request.username())
                    .fullname(request.fullName())
                    .image(null)
                    .role(role)
                    .enabled(true)
                    .build();

            var savedUser = userRepository.save(user);
            LocalDate dob = parseDob(request.dob());
            int enrollmentYear = dob == null ? LocalDate.now().getYear() : dob.getYear();
            String code = "HS" + enrollmentYear + String.format("%06d", savedUser.getId());
            StudentEntity studentEntity = StudentEntity
                    .builder()
                    .user(user)
                    .schoolClass(null)
                    .code(code)
                    .fullName(request.fullName() == null || request.fullName().isBlank()
                            ? request.username() : request.fullName())
                    .gender(request.gender())
                    .dob(dob)
                    .phone(request.phone())
                    .parentPhone(request.parentPhone())
                    .build();

            var saveStudent = studentRepository.save(studentEntity);

            var response = new RegisterResponse();
            response.setEmail(savedUser.getEmail());
            response.setRole(savedUser.getRole().getName());
            response.setUsername(savedUser.getUsername());
            response.setStudentCode(saveStudent.getCode());
            return response;
        }
    }

    @Transactional
    public RegisterResponse teacherRegister(TeacherRegisterRequest request){
        RoleEntity role = roleRepository
                .findByName("TEACHER")
                .orElseThrow(() -> new RuntimeException("khong tim thay thong tin role"));

        Optional<UserEntity> userOptional = userRepository.findByEmail(request.email());
        UserEntity user = null;

        if(userOptional.isPresent()){
            user = userOptional.get();
            if(user.getUsername().equals(request.username())){
                throw new IllegalStateException("Email và tên đăng nhập đã được sử dụng");
            }

            throw new IllegalStateException("Email đã được sử dụng");
        }else{
            user = UserEntity
                    .builder()
                    .email(request.email())
                    .password(passwordEncoder.encode(request.password()))
                    .username(request.username())
                    .fullname(request.fullName())
                    .image(null)
                    .role(role)
                    .enabled(true)
                    .build();

            var savedUser = userRepository.save(user);

            TeacherEntity teacherEntity = TeacherEntity
                    .builder()
                    .user(user)
                    .email(request.email())
                    .fullName(request.fullName())
                    .phone(request.phone())
                    .build();

            var saveTeacher = teacherRepository.save(teacherEntity);

            var response = new RegisterResponse();
            response.setEmail(savedUser.getEmail());
            response.setRole(savedUser.getRole().getName());
            response.setUsername(savedUser.getUsername());
            return response;
        }
    }

    private LocalDate parseDob(String dob) {
        if (dob == null || dob.isBlank()) return null;
        try {
            return LocalDate.parse(dob, DateTimeFormatter.ofPattern("dd-MM-uuuu").withResolverStyle(ResolverStyle.STRICT));
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Ngày sinh không hợp lệ, hãy nhập dạng 31-12-2010");
        }
    }

    public LoginResponse login(LoginRequest loginRequest){
        UsernamePasswordAuthenticationToken authenticationToken =
                UsernamePasswordAuthenticationToken.unauthenticated(loginRequest.username(),loginRequest.password());
        Authentication responseAuthentication = authenticationManager.authenticate(authenticationToken);
        if(responseAuthentication != null && responseAuthentication.isAuthenticated()){
            UserDetails principal = (UserDetails) responseAuthentication.getPrincipal();
            String token = jwtTokenUtils.createAccessToken(principal);
            String refreshToken = jwtTokenUtils.createRefreshToken(principal);

            return new LoginResponse(
                    ((JwtUser) principal).getId(), token, refreshToken,
                    SecurityConstants.ACCESS_TOKEN_EXPIRATION_SECONDS,
                    ((JwtUser) principal).getLoginUsername() ,String.join(",",
                    responseAuthentication.getAuthorities()
                            .stream()
                            .map(GrantedAuthority::getAuthority)
                            .map(r -> r.substring(5))
                            .toList()
            ));
        }
        throw new RuntimeException("Login failed");
    }

    public LoginResponse refresh(RefreshTokenRequest request) {
        String refreshToken = request.refreshToken();
        try {
            if (!jwtTokenUtils.isTokenValid(refreshToken) || !jwtTokenUtils.isRefreshToken(refreshToken)) {
                throw new BadCredentialsException("Refresh token khong hop le");
            }
        } catch (JwtException | IllegalArgumentException ex) { // hỏng hoặc hết hạn: thư viện JWT ném lỗi ngay khi đọc
            throw new BadCredentialsException("Refresh token khong hop le");
        }

        String email = jwtTokenUtils.extractUsername(refreshToken);
        JwtUser user = new JwtUser(userRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("Khong tim thay user")));
        String accessToken = jwtTokenUtils.createAccessToken(user);
        String rotatedRefreshToken = jwtTokenUtils.createRefreshToken(user);
        String role = user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(value -> value.substring(5))
                .findFirst()
                .orElse("");
        return new LoginResponse(user.getId(), accessToken, rotatedRefreshToken,
                SecurityConstants.ACCESS_TOKEN_EXPIRATION_SECONDS, user.getLoginUsername(), role);
    }
}
