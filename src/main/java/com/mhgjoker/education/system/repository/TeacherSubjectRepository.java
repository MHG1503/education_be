package com.mhgjoker.education.system.repository;

import com.mhgjoker.education.system.entity.TeacherSubjectEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TeacherSubjectRepository extends JpaRepository<TeacherSubjectEntity, Long> {

    boolean existsByTeacher_IdAndSubject_Id(Long teacherId, Long subjectId);

    TeacherSubjectEntity findByTeacher_IdAndSubject_Id(Long teacherId, Long subjectId);

    List<TeacherSubjectEntity> findAllByTeacher_Id(Long teacherId);

    List<TeacherSubjectEntity> findAllBySubject_Id(Long subjectId);

    void deleteByTeacher_IdAndSubject_Id(Long teacherId, Long subjectId);
}
