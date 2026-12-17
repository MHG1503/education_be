package com.mhgjoker.education.system.service;

import com.mhgjoker.education.system.dto.request.teaching_assignment.CreateTeachingAssignmentRequest;
import com.mhgjoker.education.system.dto.request.teaching_assignment.CreateTeachingAssignmentsRequest;
import com.mhgjoker.education.system.dto.response.teaching_assignment.TeacherClassResponse;
import com.mhgjoker.education.system.dto.response.teaching_assignment.TeachingAssignmentResponse;

import java.util.List;

public interface TeachingAssignmentService {

    TeachingAssignmentResponse create(CreateTeachingAssignmentRequest request);

    List<TeachingAssignmentResponse> createMany(CreateTeachingAssignmentsRequest request);

    List<TeachingAssignmentResponse> getAll();

    /** Phân công của tài khoản đang đăng nhập. */
    List<TeachingAssignmentResponse> getMine();

    List<TeachingAssignmentResponse> getByTeacher(Long teacherId);

    List<TeachingAssignmentResponse> getByClass(Long classId);

    List<TeachingAssignmentResponse> getBySubject(Long subjectId);

    List<TeacherClassResponse> findClassesByTeacher(Long teacherId);

    void delete(Long teacherId, Long subjectId, Long classId);

    boolean canTeacherTeachClassSubject(Long teacherId, Long subjectId, Long classId);
}
