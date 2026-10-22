package com.mhgjoker.education.system.repository;

import com.mhgjoker.education.system.entity.TeachingAssignmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TeachingAssignmentRepository extends JpaRepository<TeachingAssignmentEntity, Long> {

    boolean existsByTeacher_IdAndSubject_IdAndSchoolClass_Id(
            Long teacherId,
            Long subjectId,
            Long classId
    );

    boolean existsByTeacher_User_IdAndSubject_Id(Long userId, Long subjectId);

    boolean existsByTeacher_User_IdAndSubject_IdAndSchoolClass_Id(Long userId, Long subjectId, Long classId);

    boolean existsByTeacher_User_IdAndSchoolClass_Id(Long userId, Long classId);

    Optional<TeachingAssignmentEntity> findByTeacher_IdAndSubject_IdAndSchoolClass_Id(
            Long teacherId,
            Long subjectId,
            Long classId
    );

    List<TeachingAssignmentEntity> findAllByTeacher_Id(Long teacherId);

    List<TeachingAssignmentEntity> findAllBySchoolClass_Id(Long classId);

    List<TeachingAssignmentEntity> findAllBySubject_Id(Long subjectId);

    void deleteByTeacher_IdAndSubject_IdAndSchoolClass_Id(
            Long teacherId,
            Long subjectId,
            Long classId
    );
}
