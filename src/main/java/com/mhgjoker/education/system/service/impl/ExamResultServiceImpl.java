package com.mhgjoker.education.system.service.impl;

import com.mhgjoker.education.security.common.utils.CurrentUserUtils;
import com.cosium.spring.data.jpa.entity.graph.domain2.NamedEntityGraph;
import com.mhgjoker.education.system.dto.request.exam_result.ExamResultRequest;
import com.mhgjoker.education.system.common.PageRequestUtils;
import com.mhgjoker.education.system.dto.request.user_answer.UserAnswerRequest;
import com.mhgjoker.education.system.dto.response.exam_result.ExamResultLazyResponse;
import com.mhgjoker.education.system.dto.response.exam_result.ExamResultResponse;
import com.mhgjoker.education.system.dto.response.exam_result.SubmissionReceipt;
import com.mhgjoker.education.system.entity.*;
import com.mhgjoker.education.system.mapper.ExamResultMapper;
import com.mhgjoker.education.system.repository.ExamRepository;
import com.mhgjoker.education.system.repository.ExamResultRepository;
import com.mhgjoker.education.system.repository.QuestionRepository;
import com.mhgjoker.education.system.service.ExamResultService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExamResultServiceImpl implements ExamResultService {

    private final ExamResultRepository examResultRepository;
    private final ExamRepository examRepository;
    private final QuestionRepository questionRepository;
    private final com.mhgjoker.education.system.repository.StudentRepository studentRepository;
    private final ExamResultMapper examResultMapper;
    private final ObjectMapper objectMapper;
    private final CurrentUserUtils currentUserUtils;

    @Override
    @Transactional
    public SubmissionReceipt submitExam(UserEntity user, ExamResultRequest request) {
        if (user == null || request == null || request.getExamId() == null) {
            throw new IllegalArgumentException("Thông tin nộp bài không hợp lệ");
        }
        var exam = examRepository.findById(request.getExamId())
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy bài kiểm tra"));
        validateSubmissionWindow(user, exam);

        var submittedAt = java.time.LocalDateTime.now();
        var earliestStart = submittedAt.minusMinutes(exam.getDurationMinutes());
        var requestedStart = request.getStartedAt();
        ExamResultEntity queued = ExamResultEntity.builder()
                .exam(exam)
                .user(user)
                .startedAt(requestedStart != null && requestedStart.isAfter(earliestStart)
                        && !requestedStart.isAfter(submittedAt) ? requestedStart : earliestStart)
                .finishedAt(submittedAt)
                .userAnswers(new ArrayList<>())
                .submissionStatus(SubmissionStatus.PENDING)
                .build();
        try {
            queued.setSubmissionPayload(objectMapper.writeValueAsString(request));
            queued = examResultRepository.saveAndFlush(queued);
            return receipt(queued, "Bài làm đã được tiếp nhận và đang chờ chấm điểm");
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Không thể tiếp nhận nội dung bài làm", ex);
        } catch (DataIntegrityViolationException ex) {
            throw new IllegalStateException("Bạn đã nộp bài kiểm tra này", ex);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public SubmissionReceipt getSubmissionStatus(Long userId, Long submissionId) {
        ExamResultEntity result = examResultRepository.findById(submissionId)
                .filter(item -> item.getUser() != null && Objects.equals(item.getUser().getId(), userId))
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy lượt nộp bài"));
        return receipt(result, switch (normalizedStatus(result)) {
            case PENDING -> "Bài làm đang chờ chấm điểm";
            case PROCESSING -> "Hệ thống đang chấm bài";
            case COMPLETED -> "Chấm bài hoàn tất";
            case FAILED -> Optional.ofNullable(result.getFailureReason()).orElse("Chấm bài chưa thành công");
        });
    }

    private void validateSubmissionWindow(UserEntity user, ExamEntity exam) {
        if (!Boolean.TRUE.equals(exam.getIsPublished())) {
            throw new IllegalStateException("Bài kiểm tra chưa được công bố");
        }
        var now = java.time.LocalDateTime.now();
        if (exam.getTime() != null && now.isBefore(exam.getTime())) {
            throw new IllegalStateException("Bài kiểm tra chưa đến thời gian mở");
        }
        if (exam.getTime() != null && exam.getDurationMinutes() != null
                && now.isAfter(exam.getTime().plusMinutes(exam.getDurationMinutes()))) {
            throw new IllegalStateException("Bài kiểm tra đã kết thúc");
        }
        StudentEntity student = studentRepository.findByUser_Id(user.getId())
                .orElseThrow(() -> new IllegalStateException("Tài khoản học sinh chưa có hồ sơ"));
        exam.requireEligibleStudent(student);
        if (examResultRepository.existsByUserIdAndExamId(user.getId(), exam.getId())) {
            throw new IllegalStateException("Bạn đã nộp bài kiểm tra này");
        }
    }

    private SubmissionReceipt receipt(ExamResultEntity result, String message) {
        return new SubmissionReceipt(result.getId(), normalizedStatus(result), result.getScore(), message);
    }

    private SubmissionStatus normalizedStatus(ExamResultEntity result) {
        return result.getSubmissionStatus() == null ? SubmissionStatus.COMPLETED : result.getSubmissionStatus();
    }

    @Override
    public PaginatedResponse<ExamResultLazyResponse> list(Integer pageNum, Integer pageSize) {
        Pageable pageable = PageRequestUtils.newestFirst(pageNum, pageSize);
        UserEntity teacher = currentTeacher();
        var rs = teacher == null ? examResultRepository.findAll(pageable)
                : examResultRepository.findVisibleForTeacher(teacher.getId(), teacher.getEmail(), null, pageable);

        return new PaginatedResponse<>(
                toLazyResponses(rs.getContent()),
                rs.getTotalPages(),
                rs.getNumber(),
                rs.getTotalElements()
        );
    }

    @Override
    public PaginatedResponse<ExamResultLazyResponse> listByUserId(Long userId, Integer pageNum, Integer pageSize) {
        Pageable pageable = PageRequestUtils.newestFirst(pageNum, pageSize);
        UserEntity teacher = currentTeacher();
        var rs = teacher == null ? examResultRepository.findByUserId(userId, pageable)
                : examResultRepository.findVisibleForTeacher(teacher.getId(), teacher.getEmail(), userId, pageable);

        return new PaginatedResponse<>(
                toLazyResponses(rs.getContent()),
                rs.getTotalPages(),
                rs.getNumber(),
                rs.getTotalElements()
        );
    }

    private List<ExamResultLazyResponse> toLazyResponses(List<ExamResultEntity> entities) {
        if (entities.isEmpty()) return List.of();
        Map<Long, String> studentCodes = studentRepository.findByUser_IdIn(entities.stream()
                        .map(ExamResultEntity::getUser).filter(Objects::nonNull)
                        .map(UserEntity::getId).distinct().toList()).stream()
                .collect(Collectors.toMap(student -> student.getUser().getId(), StudentEntity::getCode));
        return entities.stream().map(entity -> {
            ExamResultLazyResponse response = examResultMapper.entityToLazyResponse(entity);
            if (entity.getUser() != null) response.setStudentCode(studentCodes.get(entity.getUser().getId()));
            return response;
        }).toList();
    }

    @Override
    public ExamResultResponse detail(Long id) {
        return examResultMapper.entityToResponse(examResultRepository
                .findById(id, NamedEntityGraph.fetching("exam_result_with_user_answers"))
                .orElse(null));
    }

    @Override
    @Transactional
    public ExamResultResponse saveOrUpdate(ExamResultEntity examEntity) {
        return examResultMapper.entityToResponse(examResultRepository.save(examEntity));
    }

    @Override
    @Transactional
    public boolean deleteById(Long id) {
        boolean isDeleted = false;
        if(examResultRepository.existsById(id)){
            assertVisible(id);
            examResultRepository.deleteById(id);
            isDeleted = true;
        }
        return isDeleted;
    }

    @SuppressWarnings("unused")
    private void gradeSynchronously(UserEntity user, ExamResultRequest request) {
        if (user == null || request == null || request.getExamId() == null) {
            throw new IllegalArgumentException("Thông tin nộp bài không hợp lệ");
        }
        ExamResultEntity examResult = new ExamResultEntity();
        var exam = examRepository.findById(request.examId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy bài kiểm tra!"));

        if (!Boolean.TRUE.equals(exam.getIsPublished())) {
            throw new IllegalStateException("Bài kiểm tra chưa được công bố");
        }
        var submissionTime = java.time.LocalDateTime.now();
        if (exam.getTime() != null && submissionTime.isBefore(exam.getTime())) {
            throw new IllegalStateException("Bài kiểm tra chưa đến thời gian mở");
        }
        if (exam.getTime() != null && exam.getDurationMinutes() != null
                && submissionTime.isAfter(exam.getTime().plusMinutes(exam.getDurationMinutes()))) {
            throw new IllegalStateException("Bài kiểm tra đã kết thúc");
        }
        if (examResultRepository.existsByUserIdAndExamId(user.getId(), exam.getId())) {
            throw new IllegalStateException("Bạn đã nộp bài kiểm tra này");
        }

        examResult.setExam(exam);
        examResult.setUser(user);
        var finishedAt = submissionTime;
        var earliestStart = finishedAt.minusMinutes(exam.getDurationMinutes());
        var requestedStart = request.getStartedAt();
        examResult.setStartedAt(requestedStart != null && requestedStart.isAfter(earliestStart)
                && !requestedStart.isAfter(finishedAt) ? requestedStart : earliestStart);
        examResult.setFinishedAt(finishedAt);
        examResult.setUserAnswers(new ArrayList<>());

        Set<QuestionEntity> examQuestions = exam.getQuestions();

        Map<Long, QuestionEntity> questionMap = examQuestions.stream()
                .collect(Collectors.toMap(QuestionEntity::getId, q -> q));

        double totalExamMark = examQuestions.stream()
                .mapToDouble(QuestionEntity::getMark)
                .sum();

        double userMark = 0.0;
        Map<Long, Set<Long>> selectedIdsByQuestion = Optional
                .ofNullable(request.getAnswerRequests()).orElseGet(List::of).stream()
                .filter(Objects::nonNull)
                .filter(answer -> answer.questionId != null && answer.selectedOptionId != null)
                .filter(answer -> questionMap.containsKey(answer.questionId))
                .collect(Collectors.groupingBy(
                        answer -> answer.questionId,
                        Collectors.mapping(answer -> answer.selectedOptionId, Collectors.toSet())));

        for (var entry : selectedIdsByQuestion.entrySet()) {
            QuestionEntity question = questionMap.get(entry.getKey());
            Map<Long, OptionEntity> availableOptions = Optional.ofNullable(question.getOptions())
                    .orElseGet(Set::of).stream()
                    .collect(Collectors.toMap(OptionEntity::getId, option -> option));
            Set<Long> selectedIds = entry.getValue().stream()
                    .filter(availableOptions::containsKey)
                    .collect(Collectors.toSet());
            Set<Long> correctIds = availableOptions.values().stream()
                    .filter(option -> Boolean.TRUE.equals(option.getIsCorrect()))
                    .map(OptionEntity::getId)
                    .collect(Collectors.toSet());
            boolean questionCorrect = !correctIds.isEmpty() && selectedIds.equals(correctIds);

            if (questionCorrect) {
                userMark += question.getMark();
            }
            for (Long selectedId : selectedIds) {
                UserAnswerEntity userAnswer = new UserAnswerEntity();
                userAnswer.setExamResult(examResult);
                userAnswer.setQuestion(question);
                userAnswer.setSelectedOption(availableOptions.get(selectedId));
                userAnswer.setIsCorrect(questionCorrect);
                examResult.getUserAnswers().add(userAnswer);
            }
        }

        double finalScore = totalExamMark > 0 ? (userMark / totalExamMark) * 10.0 : 0.0;

        examResult.setScore(finalScore);
        examResultRepository.save(examResult);
    }

    @Override
    public ExamResultResponse detailByUserIdAndExamId(Long userId, Long examId) {
        ExamResultEntity result = examResultRepository
                .findByUserIdAndExamId(userId, examId, NamedEntityGraph.fetching("exam_result_with_user_answers"))
                .orElse(null);
        if (result != null) assertVisible(result.getId());
        return examResultMapper.entityToResponse(result);
    }

    private UserEntity currentTeacher() {
        UserEntity user = currentUserUtils.getCurrentUser();
        return user != null && user.getRole() != null && "TEACHER".equals(user.getRole().getName()) ? user : null;
    }

    private void assertVisible(Long resultId) {
        UserEntity teacher = currentTeacher();
        if (teacher != null && !examResultRepository
                .isVisibleForTeacher(teacher.getId(), teacher.getEmail(), resultId)) {
            throw new SecurityException("Bạn chỉ được truy cập kết quả thuộc đề hoặc lớp mình phụ trách");
        }
    }
}
