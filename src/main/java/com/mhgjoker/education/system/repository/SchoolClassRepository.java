package com.mhgjoker.education.system.repository;

import com.mhgjoker.education.system.entity.SchoolClassEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SchoolClassRepository extends JpaRepository<SchoolClassEntity, Long> {
    /**
     * Lớp giáo viên chủ nhiệm hoặc được phân công. Dùng EXISTS và LEFT JOIN tường minh: đường dẫn như
     * c.homeroomTeacher.user.id trong WHERE là INNER JOIN nên sẽ làm mất lớp chưa có chủ nhiệm.
     */
    String TEACHER_SCOPE = """
        (h.user.id = :userId OR EXISTS (
            SELECT a.id FROM TeachingAssignmentEntity a
            WHERE a.schoolClass.id = c.id AND a.teacher.user.id = :userId))
        """;

    @Query("SELECT c FROM SchoolClassEntity c LEFT JOIN c.homeroomTeacher h WHERE " + TEACHER_SCOPE)
    Page<SchoolClassEntity> findVisibleForTeacher(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT COUNT(c) > 0 FROM SchoolClassEntity c LEFT JOIN c.homeroomTeacher h WHERE c.id = :classId AND " + TEACHER_SCOPE)
    boolean isVisibleForTeacher(@Param("userId") Long userId, @Param("classId") Long classId);

    boolean existsByHomeroomTeacher_Id(Long teacherId);
}
