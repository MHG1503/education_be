package com.mhgjoker.education.system.repository;

import com.mhgjoker.education.system.entity.ExamResultEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.cosium.spring.data.jpa.entity.graph.domain2.EntityGraph;
import java.util.List;
import java.util.Optional;
import com.mhgjoker.education.system.entity.SubmissionStatus;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

@Repository
public interface ExamResultRepository extends JpaRepository<ExamResultEntity, Long> {
    boolean existsByUserIdAndExamId(Long userId, Long examId);

    boolean existsByExamId(Long examId);

    /** Giáo viên chỉ thấy kết quả của đề do mình tạo hoặc của môn/lớp đang được phân công. */
    String TEACHER_SCOPE = """
            (e.createdBy = :teacherEmail OR EXISTS (
                SELECT a.id FROM TeachingAssignmentEntity a, StudentEntity s
                WHERE s.user.id = er.user.id AND a.schoolClass.id = s.schoolClass.id
                AND a.subject.id = e.subject.id AND a.teacher.user.id = :teacherUserId))
            """;

    @Query("SELECT er FROM ExamResultEntity er JOIN er.exam e WHERE (:userId IS NULL OR er.user.id = :userId) AND " + TEACHER_SCOPE)
    Page<ExamResultEntity> findVisibleForTeacher(@Param("teacherUserId") Long teacherUserId,
                                                 @Param("teacherEmail") String teacherEmail,
                                                 @Param("userId") Long userId,
                                                 Pageable pageable);

    @Query("SELECT COUNT(er) > 0 FROM ExamResultEntity er JOIN er.exam e WHERE er.id = :resultId AND " + TEACHER_SCOPE)
    boolean isVisibleForTeacher(@Param("teacherUserId") Long teacherUserId,
                                @Param("teacherEmail") String teacherEmail,
                                @Param("resultId") Long resultId);
    // Lấy tất cả lần làm bài của user
    Page<ExamResultEntity> findByUserId(@Param("userId") Long userId, Pageable pageable);

    Optional<ExamResultEntity> findById(Long id, EntityGraph entityGraph);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<ExamResultEntity> findTop10BySubmissionStatusOrderByFinishedAtAsc(SubmissionStatus status);


    @Query(value = """
            SELECT * FROM exam_result er INNER JOIN user_answer ua ON er.id = ua.exam_result_id
            """,
    nativeQuery = true)
    Object findByIdWithUserAnswerDetail(@Param("id") Long id);

    @Query(value = " SELECT er FROM ExamResultEntity er WHERE er.user.id = :userId AND er.exam.id = :examId")
    Optional<ExamResultEntity> findByUserIdAndExamId(@Param("userId") Long userId,
                                                     @Param("examId") Long examId,
                                                     EntityGraph entityGraph);
}
