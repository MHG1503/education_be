package com.mhgjoker.education.system.service.impl;

import com.mhgjoker.education.system.dto.request.teacher_subject.AssignTeacherSubjectRequest;
import com.mhgjoker.education.system.dto.request.teacher_subject.AssignTeacherSubjectsRequest;
import com.mhgjoker.education.system.dto.response.teacher_subject.TeacherSubjectResponse;
import com.mhgjoker.education.system.entity.SubjectEntity;
import com.mhgjoker.education.system.entity.TeacherEntity;
import com.mhgjoker.education.system.entity.TeacherSubjectEntity;
import com.mhgjoker.education.system.repository.SubjectRepository;
import com.mhgjoker.education.system.repository.TeacherRepository;
import com.mhgjoker.education.system.repository.TeacherSubjectRepository;
import com.mhgjoker.education.system.service.TeacherSubjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TeacherSubjectServiceImpl implements TeacherSubjectService {

    private final TeacherSubjectRepository teacherSubjectRepository;
    private final TeacherRepository teacherRepository;
    private final SubjectRepository subjectRepository;

    @Override
    @Transactional
    public TeacherSubjectResponse assignSubject(AssignTeacherSubjectRequest request) {
        TeacherEntity teacher = teacherRepository.findById(request.getTeacherId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy giáo viên"));

        SubjectEntity subject = subjectRepository.findById(request.getSubjectId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy môn học"));

        boolean existed = teacherSubjectRepository.existsByTeacher_IdAndSubject_Id(
                request.getTeacherId(),
                request.getSubjectId()
        );

        if (existed) {
            throw new IllegalArgumentException("Giáo viên đã được gán môn học này");
        }

        TeacherSubjectEntity entity = TeacherSubjectEntity.builder()
                .teacher(teacher)
                .subject(subject)
                .build();

        TeacherSubjectEntity saved = teacherSubjectRepository.save(entity);

        return toResponse(saved);
    }

    @Override
    @Transactional
    public List<TeacherSubjectResponse> assignSubjects(AssignTeacherSubjectsRequest request) {
        TeacherEntity teacher = teacherRepository.findById(request.getTeacherId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy giáo viên"));

        return request.getSubjectIds()
                .stream()
                .map(subjectId -> {
                    SubjectEntity subject = subjectRepository.findById(subjectId)
                            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy môn học: " + subjectId));

                    boolean existed = teacherSubjectRepository.existsByTeacher_IdAndSubject_Id(
                            teacher.getId(),
                            subject.getId()
                    );

                    if (existed) {
                        return toResponse( teacherSubjectRepository
                                .findByTeacher_IdAndSubject_Id(teacher.getId(), subject.getId()));
                    }

                    TeacherSubjectEntity entity = TeacherSubjectEntity.builder()
                            .teacher(teacher)
                            .subject(subject)
                            .build();

                    return toResponse(teacherSubjectRepository.save(entity));
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeacherSubjectResponse> getSubjectsByTeacher(Long teacherId) {
        return teacherSubjectRepository.findAllByTeacher_Id(teacherId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeacherSubjectResponse> getTeachersBySubject(Long subjectId) {
        return teacherSubjectRepository.findAllBySubject_Id(subjectId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public void removeSubject(Long teacherId, Long subjectId) {
        boolean existed = teacherSubjectRepository.existsByTeacher_IdAndSubject_Id(
                teacherId,
                subjectId
        );

        if (!existed) {
            throw new IllegalArgumentException("Giáo viên chưa được gán môn học này");
        }

        teacherSubjectRepository.deleteByTeacher_IdAndSubject_Id(teacherId, subjectId);
    }

    private TeacherSubjectResponse toResponse(TeacherSubjectEntity entity) {
        return new TeacherSubjectResponse(
                entity.getId(),
                entity.getTeacher().getId(),
                entity.getTeacher().getFullName(),
                entity.getTeacher().getEmail(),
                entity.getTeacher().getPhone(),
                entity.getSubject().getId(),
                entity.getSubject().getSubjectName()
        );
    }
}
