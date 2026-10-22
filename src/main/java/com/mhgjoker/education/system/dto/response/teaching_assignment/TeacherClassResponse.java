package com.mhgjoker.education.system.dto.response.teaching_assignment;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class TeacherClassResponse {

    private Long teacherId;
    private String teacherName;

    private Long classId;
    private String className;

    private List<SubjectResponse> subjects;

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class SubjectResponse {

        private Long id;

        private String subjectName;

        private String imageUrl;
    }

}
