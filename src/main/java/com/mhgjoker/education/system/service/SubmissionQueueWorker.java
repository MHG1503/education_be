package com.mhgjoker.education.system.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mhgjoker.education.system.dto.request.exam_result.ExamResultRequest;
import com.mhgjoker.education.system.entity.*;
import com.mhgjoker.education.system.repository.ExamResultRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "submission.queue.enabled", havingValue = "true", matchIfMissing = true)
public class SubmissionQueueWorker {

    private final ExamResultRepository examResultRepository;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelayString = "${submission.queue.poll-delay-ms:250}")
    @Transactional
    public void processPendingSubmissions() {
        List<ExamResultEntity> pending = examResultRepository
                .findTop10BySubmissionStatusOrderByFinishedAtAsc(SubmissionStatus.PENDING);
        for (ExamResultEntity result : pending) {
            try {
                result.setSubmissionStatus(SubmissionStatus.PROCESSING);
                grade(result, objectMapper.readValue(result.getSubmissionPayload(), ExamResultRequest.class));
                result.setSubmissionPayload(null);
                result.setFailureReason(null);
                result.setSubmissionStatus(SubmissionStatus.COMPLETED);
            } catch (Exception ex) {
                log.error("Cannot grade submission {}", result.getId(), ex);
                result.setFailureReason("Không thể chấm bài tự động. Vui lòng liên hệ giáo viên.");
                result.setSubmissionStatus(SubmissionStatus.FAILED);
            }
        }
        examResultRepository.saveAll(pending);
    }

    void grade(ExamResultEntity examResult, ExamResultRequest request) {
        Set<QuestionEntity> examQuestions = Optional.ofNullable(examResult.getExam().getQuestions()).orElseGet(Set::of);
        Map<Long, QuestionEntity> questionMap = examQuestions.stream()
                .collect(Collectors.toMap(QuestionEntity::getId, question -> question));
        double totalExamMark = examQuestions.stream().mapToDouble(QuestionEntity::getMark).sum();
        double userMark = 0.0;
        Map<Long, Set<Long>> selectedIdsByQuestion = Optional.ofNullable(request.getAnswerRequests())
                .orElseGet(List::of).stream().filter(Objects::nonNull)
                .filter(answer -> answer.questionId != null && answer.selectedOptionId != null)
                .filter(answer -> questionMap.containsKey(answer.questionId))
                .collect(Collectors.groupingBy(answer -> answer.questionId,
                        Collectors.mapping(answer -> answer.selectedOptionId, Collectors.toSet())));

        for (var entry : selectedIdsByQuestion.entrySet()) {
            QuestionEntity question = questionMap.get(entry.getKey());
            Map<Long, OptionEntity> availableOptions = Optional.ofNullable(question.getOptions()).orElseGet(Set::of)
                    .stream().collect(Collectors.toMap(OptionEntity::getId, option -> option));
            Set<Long> selectedIds = entry.getValue().stream().filter(availableOptions::containsKey)
                    .collect(Collectors.toSet());
            Set<Long> correctIds = availableOptions.values().stream()
                    .filter(option -> Boolean.TRUE.equals(option.getIsCorrect())).map(OptionEntity::getId)
                    .collect(Collectors.toSet());
            boolean correct = !correctIds.isEmpty() && selectedIds.equals(correctIds);
            if (correct) userMark += question.getMark();
            for (Long selectedId : selectedIds) {
                examResult.getUserAnswers().add(UserAnswerEntity.builder().examResult(examResult).question(question)
                        .selectedOption(availableOptions.get(selectedId)).isCorrect(correct).build());
            }
        }
        examResult.setScore(totalExamMark > 0 ? (userMark / totalExamMark) * 10.0 : 0.0);
    }
}
