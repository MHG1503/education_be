package com.mhgjoker.education.system.repository;

import com.mhgjoker.education.system.entity.StudentEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.security.core.parameters.P;

import java.util.List;

public interface StudentRepository extends JpaRepository<StudentEntity, Long> {

    java.util.Optional<StudentEntity> findByUser_Id(Long userId);

    java.util.Optional<StudentEntity> findByCodeIgnoreCase(String code);

    List<StudentEntity> findByUser_IdIn(List<Long> userIds);

    boolean existsByCode(String code);

    long countBySchoolClass_Id(Long classId);

    interface ClassStudentCount {
        Long getClassId();
        Long getTotal();
    }

    @Query("SELECT s.schoolClass.id AS classId, COUNT(s) AS total FROM StudentEntity s WHERE s.schoolClass.id IN :classIds GROUP BY s.schoolClass.id")
    List<ClassStudentCount> countByClassIds(@Param("classIds") List<Long> classIds);

    @Query("""
        SELECT s
        FROM StudentEntity s
        WHERE (:classId IS NULL OR s.schoolClass.id = :classId)
          AND (:unassigned = FALSE OR s.schoolClass IS NULL)
          AND (
                :keyword IS NULL
                OR LOWER(s.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(s.code) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(s.phone) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(s.parentPhone) LIKE LOWER(CONCAT('%', :keyword, '%'))
          )
          AND (:gender IS NULL OR LOWER(s.gender) = :gender)
        ORDER BY s.id DESC
    """)
    Page<StudentEntity> search(
            @Param("classId") Long classId,
            @Param("unassigned") boolean unassigned,
            @Param("gender") String gender,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    @Query("""
        SELECT s FROM StudentEntity s
        WHERE s.schoolClass.id IN (
                SELECT c.id FROM SchoolClassEntity c LEFT JOIN c.homeroomTeacher h
                WHERE """ + SchoolClassRepository.TEACHER_SCOPE + """
              )
          AND (:classId IS NULL OR s.schoolClass.id = :classId)
          AND (:keyword IS NULL OR LOWER(s.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(s.code) LIKE LOWER(CONCAT('%', :keyword, '%')))
          AND (:gender IS NULL OR LOWER(s.gender) = :gender)
        ORDER BY s.id DESC
        """)
    Page<StudentEntity> searchVisibleForTeacher(@Param("userId") Long userId,
                                                @Param("classId") Long classId,
                                                @Param("gender") String gender,
                                                @Param("keyword") String keyword,
                                                Pageable pageable);

    @Query("""
            SELECT s FROM StudentEntity s
            WHERE s.id IN (:ids)
            """)
    List<StudentEntity> findInIds(@Param("ids") List<Long> ids);

    @Query(value = """
            SELECT * FROM student s WHERE s.class_id = :classId AND s.id = :studentId
            """,
    nativeQuery = true)
    StudentEntity findBySchoolClassIdAndStudentId(@Param("classId") Long classId,
                                                  @Param("studentId") Long studentId);

    @Query(value = """
            SELECT * FROM student s WHERE s.class_id = :classId AND s.id IN :studentIds
            """,
            nativeQuery = true)
    List<StudentEntity> findBySchoolClassIdAndStudentIdInIds(@Param("classId") Long classId,
                                                             @Param("studentIds") List<Long> studentIds);
}
