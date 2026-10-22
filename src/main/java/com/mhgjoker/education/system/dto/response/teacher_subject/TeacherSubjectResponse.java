package com.mhgjoker.education.system.dto.response.teacher_subject;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class TeacherSubjectResponse {

    private Long id;

    private Long teacherId;

    private String teacherName;

    private String email;

    private String phone;

    private Long subjectId;

    private String subjectName;
}
