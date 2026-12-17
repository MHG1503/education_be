package com.mhgjoker.education.system.service.impl;

import com.mhgjoker.education.system.dto.request.student.*;
import com.mhgjoker.education.system.dto.response.student.StudentResponse;
import com.mhgjoker.education.system.entity.PaginatedResponse;
import com.mhgjoker.education.system.entity.SchoolClassEntity;
import com.mhgjoker.education.system.entity.StudentEntity;
import com.mhgjoker.education.system.entity.UserEntity;
import com.mhgjoker.education.system.repository.SchoolClassRepository;
import com.mhgjoker.education.system.repository.StudentRepository;
import com.mhgjoker.education.system.repository.UserRepository;
import com.mhgjoker.education.system.service.StudentService;
import com.mhgjoker.education.security.common.utils.CurrentUserUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class StudentServiceImpl implements StudentService {

    private static final DateTimeFormatter DOB_FORMATTER =
            DateTimeFormatter.ofPattern("dd-MM-uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final CurrentUserUtils currentUserUtils;

    @Override
    @Transactional(readOnly = true)
    public PaginatedResponse<StudentResponse> list(
            Long classId,
            String keyword,
            String gender,
            boolean unassigned,
            Integer pageNum,
            Integer pageSize
    ) {
        UserEntity currentUser = currentUserUtils.getCurrentUser();
        boolean teacher = currentUser != null && currentUser.getRole() != null
                && "TEACHER".equals(currentUser.getRole().getName());
        if (teacher && unassigned) {
            throw new SecurityException("Chỉ quản trị viên được xem học sinh chưa xếp lớp");
        }
        var pageable = PageRequest.of(pageNum, pageSize);
        var rs = teacher
                ? studentRepository.searchVisibleForTeacher(currentUser.getId(), classId, gender, normalizeKeyword(keyword), pageable)
                : studentRepository.search(classId, unassigned, gender, normalizeKeyword(keyword), pageable);

        return new PaginatedResponse<>(
                rs.getContent().stream().map(this::toResponse).toList(),
                rs.getTotalPages(),
                rs.getNumber(),
                rs.getTotalElements()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public StudentResponse detail(Long id) {
        StudentEntity student = studentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy học sinh"));

        requireClassAccess(student.getSchoolClass() == null ? null : student.getSchoolClass().getId());
        return toResponse(student);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentResponse getCurrentStudentProfile() {
        UserEntity currentUser = currentUserUtils.getCurrentUser();
        if (currentUser == null || currentUser.getRole() == null
                || !"STUDENT".equals(currentUser.getRole().getName())) {
            throw new SecurityException("Chỉ học sinh được xem hồ sơ học tập này");
        }
        return studentRepository.findByUser_Id(currentUser.getId())
                .map(this::toResponse)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy hồ sơ học sinh"));
    }

    @Override
    @Transactional(readOnly = true)
    public StudentResponse lookupByCode(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập mã học sinh");
        }
        StudentEntity student = studentRepository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy học sinh với mã này"));
        UserEntity currentUser = currentUserUtils.getCurrentUser();
        boolean admin = isAdmin(currentUser);
        Long currentClassId = student.getSchoolClass() == null ? null : student.getSchoolClass().getId();
        if (!admin && currentClassId != null
                && !schoolClassRepository.isVisibleForTeacher(currentUser.getId(), currentClassId)) {
            throw new IllegalArgumentException("Học sinh đã thuộc một lớp khác");
        }
        return toResponse(student);
    }

    @Override
    @Transactional
    public StudentResponse assignAccountLoginToStudent(StudentRequest request) {
        boolean createNew = request.getId() == null;

        requireClassAccess(request.getClassId());

        SchoolClassEntity schoolClass = schoolClassRepository.findById(request.getClassId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy lớp học"));

        StudentEntity student;

        if (createNew) {
            if (request.getUserId() == null) {
                throw new IllegalArgumentException("Vui lòng chọn tài khoản học sinh");
            }
            UserEntity user = userRepository.findById(request.getUserId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy user"));
            if (user.getRole() == null || !"STUDENT".equals(user.getRole().getName())) {
                throw new IllegalArgumentException("Tài khoản được chọn không phải tài khoản học sinh");
            }
            student = StudentEntity.builder()
                    .schoolClass(schoolClass)
                    .code(generateStudentCode(user.getId()))
                    .fullName(request.getFullName())
                    .gender(request.getGender())
                    .user(user)
                    .dob(parseDob(request.getDob()))
                    .phone(request.getPhone())
                    .parentPhone(request.getParentPhone())
                    .build();
        } else {
            student = studentRepository.findById(request.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy học sinh"));

            requireAssignableStudent(student, request.getClassId());
            student.setSchoolClass(schoolClass);
            student.setFullName(request.getFullName());
            student.setGender(request.getGender());
            student.setDob(parseDob(request.getDob()));
            student.setPhone(request.getPhone());
            student.setParentPhone(request.getParentPhone());
        }

        StudentEntity saved = studentRepository.save(student);

        return toResponse(saved);
    }

    @Override
    @Transactional
    public boolean deleteById(Long id) {
        StudentEntity student = studentRepository.findById(id).orElse(null);
        if (student == null) {
            return false;
        }
        requireClassAccess(student.getSchoolClass() == null ? null : student.getSchoolClass().getId());
        studentRepository.delete(student);
        return true;
    }

    @Override
    public void assignStudentToClass(AssignStudentClassRequest request) {
        requireClassAccess(request.getClassId());
        SchoolClassEntity schoolClass = schoolClassRepository
                .findById(request.getClassId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy lớp học"));

        StudentEntity student = studentRepository
                .findById(request.getStudentId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy học sinh"));

        requireAssignableStudent(student, request.getClassId());

        student.setSchoolClass(schoolClass);
        studentRepository.save(student);
    }

    @Override
    public void assignStudentsToClass(AssignStudentsClassRequest request) {
        requireClassAccess(request.getClassId());
        SchoolClassEntity schoolClass = schoolClassRepository
                .findById(request.getClassId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy lớp học"));

        List<Long> uniqueStudentIds = request.getStudentIds().stream().distinct().toList();
        List<StudentEntity> students = studentRepository.findInIds(uniqueStudentIds);

        if (students.size() != uniqueStudentIds.size()) {
            throw new IllegalArgumentException("Danh sách có học sinh không tồn tại");
        }
        students.forEach(student -> requireAssignableStudent(student, request.getClassId()));

        students.forEach(s -> s.setSchoolClass(schoolClass));
        studentRepository.saveAll(students);
    }

    @Override
    public void removeStudentFromClass(RemoveStudentFromClassRequest request) {
        requireClassAccess(request.getClassId());
        StudentEntity student = studentRepository
                .findBySchoolClassIdAndStudentId(request.getClassId(),request.getStudentId());
        if (student == null) {
            throw new NoSuchElementException("Học sinh không còn trong lớp này");
        }
        student.setSchoolClass(null);

        studentRepository.save(student);
    }

    @Override
    public void removeStudentsFromClass(RemoveStudentsFromClassRequest request) {
        requireClassAccess(request.getClassId());
        List<StudentEntity> students = studentRepository
                .findBySchoolClassIdAndStudentIdInIds(request.getClassId(),request.getStudentIds());
        students.forEach(s -> s.setSchoolClass(null));

        studentRepository.saveAll(students);
    }

    private StudentResponse toResponse(StudentEntity entity) {
        SchoolClassEntity schoolClass = entity.getSchoolClass();

        return new StudentResponse(
                entity.getId(),
                entity.getCode(),
                entity.getFullName(),
                entity.getGender(),
                entity.getDob(),
                entity.getPhone(),
                entity.getParentPhone(),
                schoolClass != null ? schoolClass.getId() : null,
                schoolClass != null ? schoolClass.getCode() : null,
                schoolClass != null ? schoolClass.getName() : null,
                entity.getUser() != null ? entity.getUser().getId() : null
        );
    }

    private String generateStudentCode(Long id) {
        return "HS"
                + Year.now().getValue()
                + String.format("%05d", id);
    }

    private LocalDate parseDob(String dob) {
        if (dob == null || dob.isBlank()) {
            return null;
        }

        try {
            return LocalDate.parse(dob, DOB_FORMATTER);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Ngày sinh không hợp lệ, hãy nhập dạng 31-12-2010");
        }
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }

        return keyword.trim();
    }

    private void requireClassAccess(Long classId) {
        UserEntity currentUser = currentUserUtils.getCurrentUser();
        if (currentUser == null || currentUser.getRole() == null) throw new SecurityException("Không xác định được người dùng");
        if (isAdmin(currentUser)) return;
        if (classId == null || !schoolClassRepository.isVisibleForTeacher(currentUser.getId(), classId)) {
            throw new SecurityException("Bạn không được phân công quản lý lớp này");
        }
    }

    private void requireAssignableStudent(StudentEntity student, Long targetClassId) {
        UserEntity currentUser = currentUserUtils.getCurrentUser();
        if (isAdmin(currentUser) || student.getSchoolClass() == null
                || student.getSchoolClass().getId().equals(targetClassId)) {
            return;
        }
        throw new IllegalArgumentException("Học sinh đã thuộc lớp khác; chỉ quản trị viên có thể chuyển lớp");
    }

    private boolean isAdmin(UserEntity user) {
        return user != null && user.getRole() != null && "ADMIN".equals(user.getRole().getName());
    }
}
