package com.mhgjoker.education.system.dto.request.teaching_assignment;

public record CreateTeachingAssignmentRequest(
        Long teacherId,
        Long subjectId,
        Long classId
) {
}