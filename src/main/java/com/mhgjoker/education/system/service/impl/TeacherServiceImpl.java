package com.mhgjoker.education.system.service.impl;

import com.mhgjoker.education.system.dto.response.teacher.TeacherResponse;
import com.mhgjoker.education.system.dto.request.teacher.TeacherRequest;
import com.mhgjoker.education.system.entity.PaginatedResponse;
import com.mhgjoker.education.system.entity.TeacherEntity;
import com.mhgjoker.education.system.repository.TeacherRepository;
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
        teacher.setFullName(request.fullName().trim());
        teacher.setEmail(request.email());
        teacher.setPhone(request.phone());
        if (teacher.getUser() != null) {
            teacher.getUser().setFullname(request.fullName().trim());
            teacher.getUser().setEmail(request.email());
        }
        return toResponse(teacherRepository.save(teacher));
    }

    @Override
    @Transactional
    public boolean deleteById(Long id) {
        if (!teacherRepository.existsById(id)) {
            return false;
        }

        teacherRepository.deleteById(id);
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
