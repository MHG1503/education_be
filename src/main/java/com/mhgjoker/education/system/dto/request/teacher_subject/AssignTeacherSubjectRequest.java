package com.mhgjoker.education.system.dto.request.teacher_subject;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AssignTeacherSubjectRequest {

    private Long teacherId;
    private Long subjectId;
}
