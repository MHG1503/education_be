package com.mhgjoker.education.system.repository;

import com.mhgjoker.education.system.entity.UserEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByUsername(String username);

    Optional<UserEntity> findByEmail(String email);

    @Query(value = "SELECT u FROM UserEntity u WHERE (:id IS NULL OR u.id = :id) AND (:fullname IS NULL OR u.fullname LIKE %:fullname%) AND (:username IS NULL OR u.username LIKE %:username%) AND (:email IS NULL OR u.email LIKE %:email%) AND (:keyword IS NULL OR LOWER(u.fullname) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%'))) AND (:role IS NULL OR u.role.name = :role)")
    Page<UserEntity> search(@Param("id") Long id,
                            @Param("fullname") String fullname,
                            @Param("username") String username,
                            @Param("email") String email,
                            @Param("keyword") String keyword,
                            @Param("role") String role,
                            Pageable pageable);

    @Query("""
        SELECT u FROM UserEntity u
        JOIN StudentEntity s ON s.user.id = u.id
        WHERE s.schoolClass.id IN (
                SELECT c.id FROM SchoolClassEntity c LEFT JOIN c.homeroomTeacher h
                WHERE """ + SchoolClassRepository.TEACHER_SCOPE + """
              )
          AND (:id IS NULL OR u.id = :id)
          AND (:fullname IS NULL OR LOWER(u.fullname) LIKE LOWER(CONCAT('%', :fullname, '%')))
          AND (:username IS NULL OR LOWER(u.username) LIKE LOWER(CONCAT('%', :username, '%')))
          AND (:email IS NULL OR LOWER(u.email) LIKE LOWER(CONCAT('%', :email, '%')))
          AND (:keyword IS NULL OR LOWER(u.fullname) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')))
          AND (:role IS NULL OR u.role.name = :role)
        """)
    Page<UserEntity> searchStudentsVisibleForTeacher(@Param("userId") Long teacherUserId,
                                                      @Param("id") Long id,
                                                      @Param("fullname") String fullname,
                                                      @Param("username") String username,
                                                      @Param("email") String email,
                                                      @Param("keyword") String keyword,
                                                      @Param("role") String role,
                                                      Pageable pageable);
}
