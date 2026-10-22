package com.mhgjoker.education.system.dto.response.teaching_assignment;


public record TeachingAssignmentResponse(
        Long id,
        Long teacherId,
        String teacherName,
        Long subjectId,
        String subjectName,
        Long classId,
        String classCode,
        String className
) {
}
