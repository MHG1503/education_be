package com.mhgjoker.education.system.mapper;

import com.mhgjoker.education.system.dto.response.exam_result.ExamResultLazyResponse;
import com.mhgjoker.education.system.dto.response.exam_result.ExamResultResponse;
import com.mhgjoker.education.system.entity.ExamResultEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {UserMapper.class, ExamMapper.class, UserAnswerMapper.class})
public interface ExamResultMapper {

    @Mapping(target = "studentCode", ignore = true)
    ExamResultLazyResponse entityToLazyResponse(ExamResultEntity entity);

    ExamResultResponse entityToResponse(ExamResultEntity entity);
}
