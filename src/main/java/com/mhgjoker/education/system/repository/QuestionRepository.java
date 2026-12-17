package com.mhgjoker.education.system.repository;

import com.mhgjoker.education.system.entity.QuestionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface QuestionRepository extends JpaRepository<QuestionEntity,Long> {

    /** Quyền sở hữu gắn theo email, nên đổi email giáo viên phải chuyển cả người tạo. */
    @Modifying(flushAutomatically = true)
    @Query("UPDATE QuestionEntity qe SET qe.createdBy = :newEmail WHERE qe.createdBy = :oldEmail")
    void changeOwner(@Param("oldEmail") String oldEmail, @Param("newEmail") String newEmail);

    @Query("SELECT qe FROM QuestionEntity qe WHERE qe.id IN :ids")
    List<QuestionEntity> findByIds(@Param("ids") List<Long> ids);

    @Query("SELECT qe.content FROM QuestionEntity qe WHERE qe.subject.id = :subjectId AND qe.content IN :contents "
            + "AND (:createdBy IS NULL OR qe.createdBy = :createdBy)")
    Set<String> findExistingContents(@Param("subjectId") Long subjectId, @Param("contents") Collection<String> contents,
                                     @Param("createdBy") String createdBy);

    @Query(value = """
            SELECT q.* FROM question q
            WHERE (:keyword IS NULL OR q.content LIKE %:keyword%)
            AND (:subjectId IS NULL OR q.subject_id = :subjectId)
            AND (:level IS NULL OR LOWER(q.level) IN (LOWER(:level), LOWER(:levelLabel)))
            AND (:mark IS NULL OR q.mark = :mark)
            AND (:type IS NULL OR :type = (
                SELECT CASE WHEN COUNT(*) > 1 THEN 'MULTIPLE_CHOICE' ELSE 'SINGLE_CHOICE' END
                FROM options o WHERE o.question_id = q.id AND o.is_correct = TRUE))
            AND (:createdBy IS NULL OR q.created_by = :createdBy)
            """,
            countQuery = """
            SELECT COUNT(*) FROM question q
            WHERE (:keyword IS NULL OR q.content LIKE %:keyword%)
            AND (:subjectId IS NULL OR q.subject_id = :subjectId)
            AND (:level IS NULL OR LOWER(q.level) IN (LOWER(:level), LOWER(:levelLabel)))
            AND (:mark IS NULL OR q.mark = :mark)
            AND (:type IS NULL OR :type = (
                SELECT CASE WHEN COUNT(*) > 1 THEN 'MULTIPLE_CHOICE' ELSE 'SINGLE_CHOICE' END
                FROM options o WHERE o.question_id = q.id AND o.is_correct = TRUE))
            AND (:createdBy IS NULL OR q.created_by = :createdBy)
            """,
            nativeQuery = true)
    Page<QuestionEntity> search(@Param("keyword") String keyword,
                                        @Param("subjectId") Long subjectId,
                                        @Param("level") String level,
                                        @Param("levelLabel") String levelLabel,
                                        @Param("mark") Integer mark,
                                        @Param("type") String type,
                                        @Param("createdBy") String createdBy,
                                        Pageable pageable);
}
