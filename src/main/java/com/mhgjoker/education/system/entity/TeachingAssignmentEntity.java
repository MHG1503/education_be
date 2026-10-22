package com.mhgjoker.education.system.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "teaching_assignment",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"teacher_id", "subject_id", "class_id"})
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeachingAssignmentEntity extends BaseEntity{

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Giáo viên được phân công
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false)
    private TeacherEntity teacher;

    /**
     * Môn được phân công
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private SubjectEntity subject;

    /**
     * Lớp được phân công
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "class_id", nullable = false)
    private SchoolClassEntity schoolClass;

}
