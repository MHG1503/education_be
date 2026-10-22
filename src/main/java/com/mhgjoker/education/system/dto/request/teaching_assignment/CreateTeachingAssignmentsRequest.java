package com.mhgjoker.education.system.dto.request.teaching_assignment;

import java.util.List;

public record CreateTeachingAssignmentsRequest(
        Long teacherId,
        Long subjectId,
        List<Long> classIds
) {
}
