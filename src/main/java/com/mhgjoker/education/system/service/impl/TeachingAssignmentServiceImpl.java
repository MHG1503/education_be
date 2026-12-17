package com.mhgjoker.education.system.service.impl;

import com.mhgjoker.education.system.dto.request.teaching_assignment.CreateTeachingAssignmentRequest;
import com.mhgjoker.education.system.dto.request.teaching_assignment.CreateTeachingAssignmentsRequest;
import com.mhgjoker.education.system.dto.response.teaching_assignment.TeacherClassResponse;
import com.mhgjoker.education.system.dto.response.teaching_assignment.TeachingAssignmentResponse;
import com.mhgjoker.education.system.entity.SchoolClassEntity;
import com.mhgjoker.education.system.entity.SubjectEntity;
import com.mhgjoker.education.system.entity.TeacherEntity;
import com.mhgjoker.education.system.entity.TeachingAssignmentEntity;
import com.mhgjoker.education.system.entity.TeacherSubjectEntity;
import com.mhgjoker.education.system.repository.*;
import com.mhgjoker.education.system.service.TeachingAssignmentService;
import com.mhgjoker.education.security.common.utils.CurrentUserUtils;
import lombok.RequiredArgsConstructor;
import org.simpleflatmapper.jdbc.spring.JdbcTemplateMapperFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TeachingAssignmentServiceImpl implements TeachingAssignmentService {

    private final TeachingAssignmentRepository teachingAssignmentRepository;
    private final TeacherSubjectRepository teacherSubjectRepository;
    private final TeacherRepository teacherRepository;
    private final SubjectRepository subjectRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final JdbcTemplate jdbcTemplate;
    private final CurrentUserUtils currentUserUtils;

    @Override
    @Transactional
    public TeachingAssignmentResponse create(CreateTeachingAssignmentRequest request) {
        TeacherEntity teacher = teacherRepository.findById(request.teacherId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy giáo viên"));

        SubjectEntity subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy môn học"));

        SchoolClassEntity schoolClass = schoolClassRepository.findById(request.classId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy lớp học"));

        boolean teacherCanTeachSubject = teacherSubjectRepository.existsByTeacher_IdAndSubject_Id(
                request.teacherId(),
                request.subjectId()
        );

        if (!teacherCanTeachSubject) {
            teacherSubjectRepository.save(TeacherSubjectEntity.builder().teacher(teacher).subject(subject).build());
        }

        boolean existed = teachingAssignmentRepository.existsByTeacher_IdAndSubject_IdAndSchoolClass_Id(
                request.teacherId(),
                request.subjectId(),
                request.classId()
        );

        if (existed) {
            throw new IllegalArgumentException("Phân công giảng dạy đã tồn tại");
        }

        TeachingAssignmentEntity entity = TeachingAssignmentEntity.builder()
                .teacher(teacher)
                .subject(subject)
                .schoolClass(schoolClass)
                .build();

        return toResponse(teachingAssignmentRepository.save(entity));
    }

    @Override
    @Transactional
    public List<TeachingAssignmentResponse> createMany(CreateTeachingAssignmentsRequest request) {
        return request.classIds()
                .stream()
                .map(classId -> {
                    CreateTeachingAssignmentRequest item = new CreateTeachingAssignmentRequest(
                            request.teacherId(),
                            request.subjectId(),
                            classId
                    );

                    return create(item);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeachingAssignmentResponse> getAll() {
        return teachingAssignmentRepository.findAllWithDetails().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeachingAssignmentResponse> getMine() {
        return teachingAssignmentRepository.findAllByTeacher_User_Id(currentUserUtils.getCurrentUserId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeachingAssignmentResponse> getByTeacher(Long teacherId) {
        return teachingAssignmentRepository.findAllByTeacher_Id(teacherId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeachingAssignmentResponse> getByClass(Long classId) {
        return teachingAssignmentRepository.findAllBySchoolClass_Id(classId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeachingAssignmentResponse> getBySubject(Long subjectId) {
        return teachingAssignmentRepository.findAllBySubject_Id(subjectId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public void delete(Long teacherId, Long subjectId, Long classId) {
        boolean existed = teachingAssignmentRepository.existsByTeacher_IdAndSubject_IdAndSchoolClass_Id(
                teacherId,
                subjectId,
                classId
        );

        if (!existed) {
            throw new IllegalArgumentException("Phân công giảng dạy không tồn tại");
        }

        teachingAssignmentRepository.deleteByTeacher_IdAndSubject_IdAndSchoolClass_Id(
                teacherId,
                subjectId,
                classId
        );
    }

    @Override
    @Transactional(readOnly = true)
    public boolean canTeacherTeachClassSubject(Long teacherId, Long subjectId, Long classId) {
        return teachingAssignmentRepository.existsByTeacher_IdAndSubject_IdAndSchoolClass_Id(
                teacherId,
                subjectId,
                classId
        );
    }

    private TeachingAssignmentResponse toResponse(TeachingAssignmentEntity entity) {
        return new TeachingAssignmentResponse(
                entity.getId(),
                entity.getTeacher().getId(),
                entity.getTeacher().getFullName(),
                entity.getSubject().getId(),
                entity.getSubject().getSubjectName(),
                entity.getSchoolClass().getId(),
                entity.getSchoolClass().getCode(),
                entity.getSchoolClass().getName());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeacherClassResponse> findClassesByTeacher(Long teacherId) {

        String sql = """
        SELECT
            t.id   AS teacher_id,
            t.full_name AS teacher_name,
        
            c.id   AS class_id,
            c.name AS class_name,

            s.id   AS subjects_id,
            s.subject_name AS subjects_subject_name

        FROM teaching_assignment ta
        JOIN teacher t ON t.id = ta.teacher_id
        JOIN school_class c ON ta.class_id = c.id
        JOIN subject s ON ta.subject_id = s.id

        WHERE ta.teacher_id = ?

        ORDER BY c.id, s.id
        """;

        ResultSetExtractor<List<TeacherClassResponse>> extractor =
                JdbcTemplateMapperFactory
                        .newInstance()
                        .addKeys("class_id")
                        .newResultSetExtractor(TeacherClassResponse.class);

        return jdbcTemplate.query(
                sql,
                extractor,
                teacherId
        );
    }
}
