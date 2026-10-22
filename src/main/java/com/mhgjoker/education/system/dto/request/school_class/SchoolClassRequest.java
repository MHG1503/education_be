package com.mhgjoker.education.system.dto.request.school_class;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class SchoolClassRequest {

    private Long id;

    private String code;

    private String name;

    private Long gradeId;

    private Long teacherId;
}
