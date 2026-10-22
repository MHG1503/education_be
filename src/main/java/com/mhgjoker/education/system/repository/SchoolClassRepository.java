package com.mhgjoker.education.system.repository;

import com.mhgjoker.education.system.entity.SchoolClassEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SchoolClassRepository extends JpaRepository<SchoolClassEntity, Long> {
    @Query("""
        SELECT DISTINCT c FROM SchoolClassEntity c
        LEFT JOIN TeachingAssignmentEntity a ON a.schoolClass.id = c.id
        WHERE c.homeroomTeacher.user.id = :userId OR a.teacher.user.id = :userId
        """)
    Page<SchoolClassEntity> findVisibleForTeacher(@Param("userId") Long userId, Pageable pageable);
}
