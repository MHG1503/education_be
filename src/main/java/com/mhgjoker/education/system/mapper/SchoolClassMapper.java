package com.mhgjoker.education.system.mapper;

import com.mhgjoker.education.system.dto.request.school_class.SchoolClassRequest;
import com.mhgjoker.education.system.dto.response.school_class.SchoolClassResponse;
import com.mhgjoker.education.system.entity.SchoolClassEntity;
import org.springframework.stereotype.Component;

@Component
public class SchoolClassMapper {

    public SchoolClassEntity requestToEntity(SchoolClassRequest request) {
        if (request == null) {
            return null;
        }

        return SchoolClassEntity.builder()
                .id(request.getId())
                .code(request.getCode())
                .name(request.getName())
                .build();
    }

    public SchoolClassResponse entityToResponse(SchoolClassEntity entity, long studentCount) {
        if (entity == null) {
            return null;
        }

        var grade = entity.getGrade();
        var teacher = entity.getHomeroomTeacher();

        return new SchoolClassResponse(
                entity.getId(),
                entity.getCode(),
                entity.getName(),
                grade != null ? grade.getGradeName() : null,
                grade != null ? grade.getId() : null,
                teacher != null ? teacher.getId() : null,
                teacher != null ? teacher.getFullName() : null,
                studentCount
        );
    }
}
