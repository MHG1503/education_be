package com.mhgjoker.education.system.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Builder
@Table(name = "teacher", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"email", "phone"})
})
public class TeacherEntity extends BaseEntity{

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "user_id", unique = true)
    private UserEntity user;

    @Column(nullable = false)
    private String fullName;

    private String email;

    private String phone;
}
