package com.mhgjoker.education.system.service;

import com.mhgjoker.education.system.dto.request.teacher_subject.AssignTeacherSubjectRequest;
import com.mhgjoker.education.system.dto.request.teacher_subject.AssignTeacherSubjectsRequest;
import com.mhgjoker.education.system.dto.response.teacher_subject.TeacherSubjectResponse;

import java.util.List;

public interface TeacherSubjectService {

    TeacherSubjectResponse assignSubject(AssignTeacherSubjectRequest request);

    List<TeacherSubjectResponse> assignSubjects(AssignTeacherSubjectsRequest request);

    List<TeacherSubjectResponse> getSubjectsByTeacher(Long teacherId);

    List<TeacherSubjectResponse> getTeachersBySubject(Long subjectId);

    void removeSubject(Long teacherId, Long subjectId);
}
