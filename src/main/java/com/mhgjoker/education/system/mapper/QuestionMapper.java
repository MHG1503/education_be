package com.mhgjoker.education.system.mapper;

import com.mhgjoker.education.system.common.QuestionConst;
import com.mhgjoker.education.system.dto.request.question.QuestionRequest;
import com.mhgjoker.education.system.dto.response.question.QuestionResponse;
import com.mhgjoker.education.system.entity.QuestionEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {OptionMapper.class})
public interface QuestionMapper {

    QuestionEntity requestToEntity(QuestionRequest request);

    @Mapping(source = "id", target = "id")
    @Mapping(source = "content", target = "content")
    @Mapping(source = "subject.id", target = "subjectId")
    @Mapping(source = "subject.subjectName", target = "subjectName")
    @Mapping(source = "level", target = "level")
    @Mapping(source = "mark", target = "mark")
    @Mapping(source = "options", target = "options")
    @Mapping(source = "createdBy", target = "createdBy")
    @Mapping(target = "type", expression = "java(questionType(entity))")
    QuestionResponse entityToResponse(QuestionEntity entity);

    default String questionType(QuestionEntity entity) {
        long correctCount = entity.getOptions() == null ? 0 : entity.getOptions().stream()
                .filter(option -> Boolean.TRUE.equals(option.getIsCorrect())).count();
        return correctCount > 1 ? QuestionConst.TYPE_MULTIPLE : QuestionConst.TYPE_SINGLE;
    }
}
