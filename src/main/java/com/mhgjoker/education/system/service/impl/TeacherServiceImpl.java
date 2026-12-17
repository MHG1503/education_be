package com.mhgjoker.education.system.service.impl;

import com.mhgjoker.education.system.dto.response.teacher.TeacherResponse;
import com.mhgjoker.education.system.dto.request.teacher.TeacherRequest;
import com.mhgjoker.education.system.entity.PaginatedResponse;
import com.mhgjoker.education.system.entity.TeacherEntity;
import com.mhgjoker.education.system.entity.UserEntity;
import com.mhgjoker.education.system.repository.ExamRepository;
import com.mhgjoker.education.system.repository.QuestionRepository;
import com.mhgjoker.education.system.repository.SchoolClassRepository;
import com.mhgjoker.education.system.repository.TeacherRepository;
import com.mhgjoker.education.system.repository.TeacherSubjectRepository;
import com.mhgjoker.education.system.repository.TeachingAssignmentRepository;
import com.mhgjoker.education.system.repository.UserRepository;
import com.mhgjoker.education.system.service.TeacherService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class TeacherServiceImpl implements TeacherService {

    private final TeacherRepository teacherRepository;
    private final UserRepository userRepository;
    private final QuestionRepository questionRepository;
    private final ExamRepository examRepository;
    private final TeachingAssignmentRepository teachingAssignmentRepository;
    private final TeacherSubjectRepository teacherSubjectRepository;
    private final SchoolClassRepository schoolClassRepository;

    @Override
    @Transactional(readOnly = true)
    public PaginatedResponse<TeacherResponse> list(String keyword, Integer pageNum, Integer pageSize) {

        if(!StringUtils.hasText(keyword)){
            keyword = null;
        }

        var rs = teacherRepository
                .search(keyword,PageRequest.of(pageNum, pageSize));

        return new PaginatedResponse<>(
                rs.getContent().stream().map(this::toResponse).toList(),
                rs.getTotalPages(),
                rs.getNumber(),
                rs.getTotalElements()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public TeacherResponse detail(Long id) {
        TeacherEntity teacher = teacherRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy giáo viên"));

        return toResponse(teacher);
    }

    @Override
    @Transactional
    public TeacherResponse saveOrUpdate(TeacherRequest request) {
        if (request.id() == null) throw new IllegalArgumentException("Tạo giáo viên mới phải tạo kèm tài khoản đăng nhập");
        TeacherEntity teacher = teacherRepository.findById(request.id())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy giáo viên"));
        UserEntity user = teacher.getUser();
        // Đăng nhập tìm theo email nên hai tài khoản trùng email sẽ cùng bị khóa ngoài.
        userRepository.findByEmail(request.email())
                .filter(other -> user == null || !other.getId().equals(user.getId()))
                .ifPresent(other -> { throw new IllegalStateException("Email đã được tài khoản khác sử dụng"); });
        if (user != null && user.getEmail() != null && !user.getEmail().equals(request.email())) {
            questionRepository.changeOwner(user.getEmail(), request.email());
            examRepository.changeOwner(user.getEmail(), request.email());
        }
        teacher.setFullName(request.fullName().trim());
        teacher.setEmail(request.email());
        teacher.setPhone(request.phone());
        if (user != null) {
            user.setFullname(request.fullName().trim());
            user.setEmail(request.email());
        }
        return toResponse(teacherRepository.save(teacher));
    }

    @Override
    @Transactional
    public boolean deleteById(Long id) {
        TeacherEntity teacher = teacherRepository.findById(id).orElse(null);
        if (teacher == null) {
            return false;
        }
        if (teachingAssignmentRepository.existsByTeacher_Id(id)) {
            throw new IllegalStateException("Giáo viên đang được phân công giảng dạy. Hãy gỡ phân công trước khi xóa");
        }
        if (schoolClassRepository.existsByHomeroomTeacher_Id(id)) {
            throw new IllegalStateException("Giáo viên đang chủ nhiệm lớp. Hãy đổi chủ nhiệm trước khi xóa");
        }
        // teacher_subject được tạo tự động khi phân công nên phải dọn cùng hồ sơ và tài khoản đăng nhập.
        teacherSubjectRepository.deleteAll(teacherSubjectRepository.findAllByTeacher_Id(id));
        teacherRepository.delete(teacher);
        if (teacher.getUser() != null) {
            userRepository.delete(teacher.getUser());
        }
        return true;
    }

    private TeacherResponse toResponse(TeacherEntity entity) {
        return new TeacherResponse(
                entity.getId(),
                entity.getFullName(),
                entity.getEmail(),
                entity.getPhone()
        );
    }
}
