package com.mhgjoker.education.system.dto.response.school_class;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class SchoolClassResponse {

    private Long id;

    private String code;

    private String name;

    private String gradeName;

    private Long gradeId;

    private Long homeroomTeacherId;

    private String homeroomTeacherName;

    private Long studentCount;
}
