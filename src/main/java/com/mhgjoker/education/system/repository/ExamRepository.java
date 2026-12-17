package com.mhgjoker.education.system.repository;

import com.cosium.spring.data.jpa.entity.graph.domain2.EntityGraph;
import com.mhgjoker.education.system.entity.ExamEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamRepository extends JpaRepository<ExamEntity, Long>, JpaSpecificationExecutor<ExamEntity> {

    Optional<ExamEntity> findById(Long id, EntityGraph entityGraph);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE ExamEntity e SET e.createdBy = :newEmail WHERE e.createdBy = :oldEmail")
    void changeOwner(@Param("oldEmail") String oldEmail, @Param("newEmail") String newEmail);
}
