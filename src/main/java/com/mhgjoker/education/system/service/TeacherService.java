package com.mhgjoker.education.system.service;

import com.mhgjoker.education.system.dto.response.teacher.TeacherResponse;
import com.mhgjoker.education.system.dto.request.teacher.TeacherRequest;
import com.mhgjoker.education.system.entity.PaginatedResponse;

public interface TeacherService {

    PaginatedResponse<TeacherResponse> list(String keyword, Integer pageNum, Integer pageSize);

    TeacherResponse detail(Long id);

    TeacherResponse saveOrUpdate(TeacherRequest request);

    boolean deleteById(Long id);
}
