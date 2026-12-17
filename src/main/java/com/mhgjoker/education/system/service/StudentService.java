package com.mhgjoker.education.system.service;

import com.mhgjoker.education.system.dto.request.student.*;
import com.mhgjoker.education.system.dto.response.student.StudentResponse;
import com.mhgjoker.education.system.entity.PaginatedResponse;

public interface StudentService {

    PaginatedResponse<StudentResponse> list(
            Long classId,
            String keyword,
            String gender,
            boolean unassigned,
            Integer pageNum,
            Integer pageSize
    );

    StudentResponse detail(Long id);

    StudentResponse getCurrentStudentProfile();

    StudentResponse lookupByCode(String code);

    StudentResponse assignAccountLoginToStudent(StudentRequest request);

    boolean deleteById(Long id);

    void assignStudentToClass(AssignStudentClassRequest request);

    void assignStudentsToClass(AssignStudentsClassRequest request);

    void removeStudentFromClass(RemoveStudentFromClassRequest request);

    void removeStudentsFromClass(RemoveStudentsFromClassRequest request);
}
