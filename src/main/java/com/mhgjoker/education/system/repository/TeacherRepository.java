package com.mhgjoker.education.system.repository;

import com.mhgjoker.education.system.entity.TeacherEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TeacherRepository extends JpaRepository<TeacherEntity, Long> {

    @Query("""
        SELECT t
        FROM TeacherEntity t
        WHERE :keyword IS NULL
           OR LOWER(t.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
           OR LOWER(t.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
           OR LOWER(t.phone) LIKE LOWER(CONCAT('%', :keyword, '%'))
    """)
    Page<TeacherEntity> search(
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
