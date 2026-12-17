package com.mhgjoker.education.system.service.impl;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.mhgjoker.education.system.repository.StudentRepository;
import com.mhgjoker.education.security.common.constants.SecurityConstants;
import com.mhgjoker.education.security.common.utils.CurrentUserUtils;
import com.mhgjoker.education.system.dto.request.school_class.SchoolClassRequest;
import com.mhgjoker.education.system.dto.response.school_class.SchoolClassResponse;
import com.mhgjoker.education.system.dto.response.subject.SubjectResponse;
import com.mhgjoker.education.system.entity.*;
import com.mhgjoker.education.system.mapper.SchoolClassMapper;
import com.mhgjoker.education.system.repository.GradeRepository;
import com.mhgjoker.education.system.repository.SchoolClassRepository;
import com.mhgjoker.education.system.repository.TeacherRepository;
import com.mhgjoker.education.system.service.SchoolClassService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SchoolClassServiceImpl implements SchoolClassService {

    private final SchoolClassRepository repository;

    private final GradeRepository gradeRepository;

    private final TeacherRepository teacherRepository;

    private final StudentRepository studentRepository;

    private final CurrentUserUtils currentUserUtils;

    private final SchoolClassMapper mapper;

    @Override
    public PaginatedResponse<SchoolClassResponse> list(Integer pageNum, Integer pageSize) {
        Pageable pageable = PageRequest.of(pageNum, pageSize);
        UserEntity currentUser = currentUserUtils.getCurrentUser();
        boolean teacher = currentUser != null && currentUser.getRole() != null
                && "TEACHER".equals(currentUser.getRole().getName());
        Page<SchoolClassEntity> result = teacher
                ? repository.findVisibleForTeacher(currentUser.getId(), pageable)
                : repository.findAll(pageable);

        List<Long> classIds = result.getContent().stream().map(SchoolClassEntity::getId).toList();
        Map<Long, Long> studentCounts = classIds.isEmpty() ? Map.of()
                : studentRepository.countByClassIds(classIds).stream()
                    .collect(Collectors.toMap(StudentRepository.ClassStudentCount::getClassId, StudentRepository.ClassStudentCount::getTotal));

        return new PaginatedResponse<>(
                result.getContent().stream()
                        .map(item -> mapper.entityToResponse(item, studentCounts.getOrDefault(item.getId(), 0L)))
                        .toList(),
                result.getTotalPages(),
                result.getNumber(),
                result.getTotalElements());
    }

    @Override
    public SchoolClassResponse detail(Long id) {
        var detail = repository
                .findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy chi tiết"));

        UserEntity currentUser = currentUserUtils.getCurrentUser();
        if (currentUser != null && currentUser.getRole() != null && "TEACHER".equals(currentUser.getRole().getName())
                && !repository.isVisibleForTeacher(currentUser.getId(), id)) {
            throw new SecurityException("Bạn không chủ nhiệm hoặc dạy lớp này");
        }
        return mapper.entityToResponse(detail, studentRepository.countBySchoolClass_Id(id));
    }

    @Override
    public SchoolClassResponse saveOrUpdate(SchoolClassRequest request) {
        SchoolClassEntity schoolClassEntity;

        TeacherEntity teacherEntity = request.getTeacherId() == null
                ? null
                : teacherRepository.findById(request.getTeacherId())
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy giáo viên chủ nhiệm"));

        GradeEntity gradeEntity = gradeRepository.findById(request.getGradeId())
                .orElseThrow(() -> new RuntimeException("Grade not found"));


        if (request.getId() != null) {
            // --- Update ---
            schoolClassEntity = repository.findById(request.getId())
                    .orElseThrow(() -> new RuntimeException("Class not found"));

            schoolClassEntity.setCode(request.getCode());
            schoolClassEntity.setName(request.getName());
            schoolClassEntity.setGrade(gradeEntity);
            schoolClassEntity.setHomeroomTeacher(teacherEntity);
        } else {
            // --- Create ---
            schoolClassEntity = mapper.requestToEntity(request);
            schoolClassEntity.setGrade(gradeEntity);
            schoolClassEntity.setHomeroomTeacher(teacherEntity);
        }

        var saved = repository.save(schoolClassEntity);
        return mapper.entityToResponse(saved, studentRepository.countBySchoolClass_Id(saved.getId()));
    }

    @Override
    public boolean deleteById(Long id) {
        boolean isDeleted = false;
        if(repository.existsById(id)){
            repository.deleteById(id);
            isDeleted = true;
        }
        return isDeleted;
    }
}
