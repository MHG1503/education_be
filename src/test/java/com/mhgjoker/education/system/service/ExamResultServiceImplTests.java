package com.mhgjoker.education.system.service;

import com.mhgjoker.education.system.dto.request.exam_result.ExamResultRequest;
import com.mhgjoker.education.system.entity.ExamEntity;
import com.mhgjoker.education.system.entity.ExamResultEntity;
import com.mhgjoker.education.system.entity.OptionEntity;
import com.mhgjoker.education.system.entity.QuestionEntity;
import com.mhgjoker.education.system.entity.UserEntity;
import com.mhgjoker.education.system.mapper.ExamResultMapper;
import com.mhgjoker.education.system.repository.ExamRepository;
import com.mhgjoker.education.system.repository.ExamResultRepository;
import com.mhgjoker.education.system.repository.QuestionRepository;
import com.mhgjoker.education.system.repository.StudentRepository;
import com.mhgjoker.education.system.entity.StudentEntity;
import com.mhgjoker.education.system.entity.SchoolClassEntity;
import com.mhgjoker.education.system.service.impl.ExamResultServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

class ExamResultServiceImplTests {

    private final ExamResultRepository examResultRepository = mock(ExamResultRepository.class);
    private final ExamRepository examRepository = mock(ExamRepository.class);
    private final QuestionRepository questionRepository = mock(QuestionRepository.class);
    private final StudentRepository studentRepository = mock(StudentRepository.class);
    private final ExamResultMapper examResultMapper = mock(ExamResultMapper.class);
    private ExamResultServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ExamResultServiceImpl(examResultRepository, examRepository, questionRepository, studentRepository,
                examResultMapper, new ObjectMapper().findAndRegisterModules());
    }

    @Test
    void rejectsSubmissionForUnpublishedExam() {
        UserEntity user = UserEntity.builder().id(7L).build();
        ExamEntity exam = ExamEntity.builder().id(11L).isPublished(false).durationMinutes(30)
                .questions(Set.of()).build();
        when(examRepository.findById(11L)).thenReturn(Optional.of(exam));

        assertThrows(IllegalStateException.class,
                () -> service.submitExam(user, requestFor(11L)));
        verifyNoInteractions(examResultRepository);
    }

    @Test
    void rejectsDuplicateSubmission() {
        UserEntity user = UserEntity.builder().id(7L).build();
        SchoolClassEntity schoolClass = SchoolClassEntity.builder().id(2L).build();
        ExamEntity exam = ExamEntity.builder().id(11L).isPublished(true).durationMinutes(30).schoolClass(schoolClass)
                .questions(Set.of()).build();
        when(examRepository.findById(11L)).thenReturn(Optional.of(exam));
        when(studentRepository.findByUser_Id(7L)).thenReturn(Optional.of(StudentEntity.builder().schoolClass(schoolClass).build()));
        when(examResultRepository.existsByUserIdAndExamId(7L, 11L)).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> service.submitExam(user, requestFor(11L)));
    }

    @Test
    void workerScoresMultipleChoiceOnlyWhenSelectionMatchesAllCorrectOptions() {
        UserEntity user = UserEntity.builder().id(7L).build();
        QuestionEntity question = QuestionEntity.builder().id(21L).mark(4).build();
        OptionEntity correctA = OptionEntity.builder().id(31L).question(question).isCorrect(true).build();
        OptionEntity correctB = OptionEntity.builder().id(32L).question(question).isCorrect(true).build();
        OptionEntity wrong = OptionEntity.builder().id(33L).question(question).isCorrect(false).build();
        question.setOptions(Set.of(correctA, correctB, wrong));
        ExamEntity exam = ExamEntity.builder().id(11L).isPublished(true).durationMinutes(30)
                .questions(Set.of(question)).build();
        ExamResultRequest request = requestFor(11L);
        request.setAnswerRequests(List.of(
                new com.mhgjoker.education.system.dto.request.user_answer.UserAnswerRequest(21L, 31L),
                new com.mhgjoker.education.system.dto.request.user_answer.UserAnswerRequest(21L, 32L)));
        ExamResultEntity result = ExamResultEntity.builder().user(user).exam(exam)
                .userAnswers(new java.util.ArrayList<>()).build();
        SubmissionQueueWorker worker = new SubmissionQueueWorker(examResultRepository,
                new ObjectMapper().findAndRegisterModules());
        worker.grade(result, request);

        assertEquals(10.0, result.getScore());
        assertEquals(2, result.getUserAnswers().size());
    }

    private ExamResultRequest requestFor(Long examId) {
        ExamResultRequest request = new ExamResultRequest();
        request.setExamId(examId);
        request.setAnswerRequests(List.of());
        return request;
    }
}
