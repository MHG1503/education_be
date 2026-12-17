package com.mhgjoker.education.system.service.impl;

import com.cosium.spring.data.jpa.entity.graph.domain2.NamedEntityGraph;
import com.mhgjoker.education.system.dto.request.exam.AssignQuestionRequest;
import com.mhgjoker.education.system.dto.request.exam.ExamRequest;
import com.mhgjoker.education.system.dto.request.exam.RemoveQuestionRequest;
import com.mhgjoker.education.system.dto.response.exam.ExamLazyResponse;
import com.mhgjoker.education.system.dto.response.exam.ExamResponse;
import com.mhgjoker.education.system.entity.*;
import com.mhgjoker.education.system.mapper.ExamMapper;
import com.mhgjoker.education.system.repository.ExamRepository;
import com.mhgjoker.education.system.repository.ExamResultRepository;
import com.mhgjoker.education.system.repository.GradeRepository;
import com.mhgjoker.education.system.repository.QuestionRepository;
import com.mhgjoker.education.system.repository.SubjectRepository;
import com.mhgjoker.education.system.service.ExamService;
import com.mhgjoker.education.security.common.utils.CurrentUserUtils;
import com.mhgjoker.education.system.repository.SchoolClassRepository;
import com.mhgjoker.education.system.repository.StudentRepository;
import com.mhgjoker.education.system.repository.TeachingAssignmentRepository;
import lombok.RequiredArgsConstructor;
import com.mhgjoker.education.system.common.PageRequestUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExamServiceImpl implements ExamService {

    private final ExamRepository examRepository;
    private final ExamResultRepository examResultRepository;
    private final QuestionRepository questionRepository;
    private final GradeRepository gradeRepository;
    private final SubjectRepository subjectRepository;
    private final ExamMapper examMapper;
    private final SchoolClassRepository schoolClassRepository;
    private final StudentRepository studentRepository;
    private final TeachingAssignmentRepository teachingAssignmentRepository;
    private final CurrentUserUtils currentUserUtils;
    @Override
    public PaginatedResponse<ExamLazyResponse> list(Integer pageNum, Integer pageSize) {
        Pageable pageable = PageRequestUtils.newestFirst(pageNum, pageSize);
        UserEntity currentUser = currentUserUtils.getCurrentUser();
        Specification<ExamEntity> scope = isTeacher(currentUser)
                ? (root, query, cb) -> cb.equal(root.get("createdBy"), currentUser.getEmail())
                : null;
        var rs = scope == null ? examRepository.findAll(pageable) : examRepository.findAll(scope, pageable);

        return new PaginatedResponse<>(
                rs.getContent().stream().map(examMapper::entityToLazyResponse).toList(),
                rs.getTotalPages(),
                rs.getNumber(),
                rs.getTotalElements()
        );
    }

    @Override
    public PaginatedResponse<ExamLazyResponse> listAvailable(
            Integer pageNum, Integer pageSize, Long subjectId, String keyword) {
        Pageable pageable = PageRequestUtils.newestFirst(pageNum, pageSize);
        UserEntity currentUser = currentUserUtils.getCurrentUser();
        StudentEntity student = studentRepository.findByUser_Id(currentUser.getId())
                .orElseThrow(() -> new IllegalStateException("Tài khoản học sinh chưa có hồ sơ lớp học"));
        Long schoolClassId = student.getSchoolClass() == null ? null : student.getSchoolClass().getId();
        Specification<ExamEntity> specification = (root, query, criteriaBuilder) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            predicates.add(criteriaBuilder.isTrue(root.get("isPublished")));
            var openToAll = criteriaBuilder.isNull(root.get("schoolClass"));
            predicates.add(schoolClassId == null ? openToAll : criteriaBuilder.or(
                    openToAll, criteriaBuilder.equal(root.get("schoolClass").get("id"), schoolClassId)));

            if (subjectId != null) {
                predicates.add(criteriaBuilder.equal(root.get("subject").get("id"), subjectId));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("title")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), pattern)
                ));
            }
            return criteriaBuilder.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };

        var result = examRepository.findAll(specification, pageable);
        return new PaginatedResponse<>(
                result.getContent().stream().map(examMapper::entityToLazyResponse).toList(),
                result.getTotalPages(),
                result.getNumber(),
                result.getTotalElements()
        );
    }

    @Override
    public ExamResponse detail(Long id) {
        ExamEntity exam = examRepository
                .findById(id, NamedEntityGraph.fetching("exam_with_grade_subject_questions"))
                .orElse(null);
        if (exam != null && isTeacher(currentUserUtils.getCurrentUser())
                && !java.util.Objects.equals(exam.getCreatedBy(), currentUserUtils.getCurrentUser().getEmail())) {
            throw new SecurityException("Bạn chỉ được truy cập đề do mình tạo");
        }
        return examMapper.entityToResponse(exam);
    }

    @Override
    public ExamResponse detailAvailable(Long id) {
        ExamEntity exam = examRepository
                .findById(id, NamedEntityGraph.fetching("exam_with_grade_subject_questions"))
                .filter(item -> Boolean.TRUE.equals(item.getIsPublished()))
                .orElseThrow(() -> new RuntimeException("Không tìm thấy bài thi đã công bố"));
        StudentEntity student = studentRepository.findByUser_Id(currentUserUtils.getCurrentUserId())
                .orElseThrow(() -> new IllegalStateException("Tài khoản học sinh chưa có hồ sơ"));
        exam.requireEligibleStudent(student);
        LocalDateTime now = LocalDateTime.now();
        if (exam.getTime() != null && now.isBefore(exam.getTime())) {
            throw new IllegalStateException("Bài thi chưa đến thời gian mở");
        }
        if (exam.getTime() != null && exam.getDurationMinutes() != null
                && now.isAfter(exam.getTime().plusMinutes(exam.getDurationMinutes()))) {
            throw new IllegalStateException("Bài thi đã kết thúc");
        }
        ExamResponse response = examMapper.entityToResponse(exam);
        hideCorrectAnswers(response);
        return response;
    }

    @Override
    @Transactional
    public ExamResponse saveOrUpdate(ExamRequest request) {

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

        // TODO chua xong method nay
        Long examId = request.getId();
        String title = request.getTitle();
        String description = request.getDescription();
        String time = request.getTime();
        Double totalMark = request.getTotalMarks();
        Integer durationMinutes = request.getDurationMinutes();
        Boolean isPublished = request.getIsPublished();
        Long gradeId = request.getGradeId();
        Long subjectId = request.getSubjectId();
        Long classId = request.getClassId();
        Set<Long> questionIds = request.getQuestionIds();
        GradeEntity grade = gradeRepository
                .findById(gradeId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy lớp"));

        SubjectEntity subject = subjectRepository
                .findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy môn học"));
        SchoolClassEntity schoolClass = classId == null ? null : schoolClassRepository.findById(classId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy lớp học"));
        UserEntity currentUser = currentUserUtils.getCurrentUser();
        if (isTeacher(currentUser)) {
            boolean assigned = classId == null
                    ? teachingAssignmentRepository.existsByTeacher_User_IdAndSubject_Id(currentUser.getId(), subjectId)
                    : teachingAssignmentRepository.existsByTeacher_User_IdAndSubject_IdAndSchoolClass_Id(
                            currentUser.getId(), subjectId, classId);
            if (!assigned) {
                throw new SecurityException("Bạn chưa được phân công dạy môn này trong phạm vi đã chọn");
            }
        }


        List<QuestionEntity> questions = questionRepository
                .findByIds(questionIds == null ? List.of() : questionIds.stream().toList());

        ExamEntity exam;
        if(request.getId() != null){
            exam = examRepository
                    .findById(examId)
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy bài thi này"));
            if (isTeacher(currentUser) && !java.util.Objects.equals(exam.getCreatedBy(), currentUser.getEmail())) {
                throw new SecurityException("Bạn chỉ được cập nhật đề do mình tạo");
            }
        }else{
            exam = new ExamEntity();
        }

        assertTeacherCanUse(currentUser, questions, subject, exam);

        LocalDateTime examTime = time == null || time.isBlank() ? null : LocalDateTime.parse(time, formatter);

        exam.setTitle(title);
        exam.setDescription(description);
        exam.setTime(examTime);
        exam.setTotalMarks(totalMark);
        exam.setDurationMinutes(durationMinutes);
        exam.setIsPublished(isPublished);
        exam.setGrade(grade);
        exam.setSubject(subject);
        exam.setSchoolClass(schoolClass);
        exam.setQuestions(new HashSet<>(questions));
        return examMapper.entityToResponse(examRepository.save(exam));
    }

    private void hideCorrectAnswers(ExamResponse response) {
        if (response == null || response.getQuestions() == null) return;
        response.getQuestions().stream()
                .filter(question -> question.getOptions() != null)
                .flatMap(question -> question.getOptions().stream())
                .forEach(option -> option.setIsCorrect(null));
    }

    private boolean isTeacher(UserEntity user) {
        return user != null && user.getRole() != null && "TEACHER".equals(user.getRole().getName());
    }

    @Override
    @Transactional
    public boolean deleteById(Long id) {
        boolean isDeleted = false;
        ExamEntity exam = examRepository.findById(id).orElse(null);
        if (exam != null) {
            assertTeacherOwns(exam, "xóa");
            if (examResultRepository.existsByExamId(id)) {
                throw new IllegalStateException("Đề đã có học sinh nộp bài nên không thể xóa. Hãy ẩn đề thay vì xóa");
            }
            examRepository.deleteById(id);
            isDeleted = true;
        }
        return isDeleted;
    }

    @Override
    @Transactional
    public void assignQuestions(AssignQuestionRequest request) {
        ExamEntity exam = examRepository
                .findById(request.examId)
                .orElseThrow(() -> new RuntimeException("Khong tim thay bai kiem tra"));
        assertTeacherOwns(exam, "thay đổi câu hỏi của");

        List<QuestionEntity> questions = questionRepository.findByIds(request.getQuestionIds());
        assertTeacherCanUse(currentUserUtils.getCurrentUser(), questions, exam.getSubject(), exam);
        if(exam.getQuestions() == null){
            exam.setQuestions(new HashSet<>());
        }
        exam.getQuestions().addAll(questions);
        examRepository.save(exam);
    }

    @Override
    @Transactional
    public void removeQuestions(RemoveQuestionRequest request) {
        ExamEntity exam = examRepository
                .findById(request.examId)
                .orElseThrow(() -> new RuntimeException("Khong tim thay bai kiem tra"));
        assertTeacherOwns(exam, "thay đổi câu hỏi của");

        List<QuestionEntity> questions = questionRepository.findByIds(request.getQuestionIds());
        questions.forEach(exam.getQuestions()::remove);
        examRepository.save(exam);
    }

    /** Câu đã có sẵn trong đề được giữ nguyên để đề cũ vẫn sửa được; câu thêm mới phải đúng môn và do giáo viên soạn. */
    private void assertTeacherCanUse(UserEntity user, List<QuestionEntity> questions, SubjectEntity subject, ExamEntity exam) {
        if (!isTeacher(user)) return;
        Set<Long> existing = exam.getQuestions() == null ? Set.of() : exam.getQuestions().stream()
                .map(QuestionEntity::getId).collect(java.util.stream.Collectors.toSet());
        boolean allowed = questions.stream()
                .filter(question -> !existing.contains(question.getId()))
                .allMatch(question -> java.util.Objects.equals(question.getCreatedBy(), user.getEmail())
                        && question.getSubject() != null && subject != null
                        && java.util.Objects.equals(question.getSubject().getId(), subject.getId()));
        if (!allowed) {
            throw new SecurityException("Đề chỉ được dùng câu hỏi đúng môn và do bạn soạn");
        }
    }

    private void assertTeacherOwns(ExamEntity exam, String action) {
        UserEntity currentUser = currentUserUtils.getCurrentUser();
        if (isTeacher(currentUser)
                && !java.util.Objects.equals(exam.getCreatedBy(), currentUser.getEmail())) {
            throw new SecurityException("Bạn chỉ được " + action + " đề do mình tạo");
        }
    }
}
