package com.mhgjoker.education.system.dto.request.student;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StudentRequest {

    Long id;

    Long classId;

    Long userId;

    String fullName;

    String gender;

    String dob; // dd-MM-yyyy

    String phone;

    String parentPhone;
}
