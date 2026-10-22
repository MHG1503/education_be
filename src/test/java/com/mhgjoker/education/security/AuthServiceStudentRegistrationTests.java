package com.mhgjoker.education.security;

import com.mhgjoker.education.security.common.utils.JwtTokenUtils;
import com.mhgjoker.education.security.dto.request.StudentRegisterRequest;
import com.mhgjoker.education.security.service.AuthService;
import com.mhgjoker.education.system.entity.RoleEntity;
import com.mhgjoker.education.system.entity.StudentEntity;
import com.mhgjoker.education.system.entity.UserEntity;
import com.mhgjoker.education.system.repository.RoleRepository;
import com.mhgjoker.education.system.repository.StudentRepository;
import com.mhgjoker.education.system.repository.TeacherRepository;
import com.mhgjoker.education.system.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceStudentRegistrationTests {

    @Mock private UserRepository userRepository;
    @Mock private TeacherRepository teacherRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private StudentRepository studentRepository;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtTokenUtils jwtTokenUtils;

    @Test
    void studentRegistrationReturnsCodeAndNeverSelfAssignsRequestedClass() {
        RoleEntity role = RoleEntity.builder().name("STUDENT").build();
        UserEntity savedUser = UserEntity.builder()
                .id(7L)
                .username("minhanh")
                .email("minhanh@example.com")
                .role(role)
                .build();
        when(roleRepository.findByName("STUDENT")).thenReturn(Optional.of(role));
        when(userRepository.findByEmail("minhanh@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Education@123")).thenReturn("encoded");
        when(userRepository.save(any(UserEntity.class))).thenReturn(savedUser);
        when(studentRepository.save(any(StudentEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuthService service = new AuthService(
                userRepository, teacherRepository, roleRepository, passwordEncoder,
                studentRepository, authenticationManager, jwtTokenUtils);

        var response = service.studentRegister(new StudentRegisterRequest(
                "minhanh", "minhanh@example.com", "Education@123", 99L,
                "Nguyễn Minh Anh", null, null, null, null));

        ArgumentCaptor<StudentEntity> studentCaptor = ArgumentCaptor.forClass(StudentEntity.class);
        org.mockito.Mockito.verify(studentRepository).save(studentCaptor.capture());
        assertThat(studentCaptor.getValue().getSchoolClass()).isNull();
        assertThat(studentCaptor.getValue().getFullName()).isEqualTo("Nguyễn Minh Anh");
        assertThat(response.getStudentCode()).isEqualTo(studentCaptor.getValue().getCode());
        assertThat(response.getStudentCode()).startsWith("HS");
    }
}
