package com.mhgjoker.education.system.dto.request.teacher_subject;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AssignTeacherSubjectsRequest {

    private Long teacherId;
    private List<Long> subjectIds;
}
