package com.mhgjoker.education.system.service;

import com.mhgjoker.education.system.dto.request.school_class.SchoolClassRequest;
import com.mhgjoker.education.system.dto.response.school_class.SchoolClassResponse;
import com.mhgjoker.education.system.entity.PaginatedResponse;

public interface SchoolClassService {

    PaginatedResponse<SchoolClassResponse> list(Integer pageNum, Integer pageSize);

    SchoolClassResponse detail(Long id);

    SchoolClassResponse saveOrUpdate(SchoolClassRequest request);

    boolean deleteById(Long id);

}
