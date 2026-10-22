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
        Pageable pageable = PageRequestUtils.of(pageNum, pageSize);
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
        Pageable pageable = PageRequestUtils.of(pageNum, pageSize);
        UserEntity currentUser = currentUserUtils.getCurrentUser();
        StudentEntity student = studentRepository.findByUser_Id(currentUser.getId())
                .orElseThrow(() -> new IllegalStateException("Tài khoản học sinh chưa có hồ sơ lớp học"));
        Long schoolClassId = student.getSchoolClass() == null ? null : student.getSchoolClass().getId();
        Specification<ExamEntity> specification = (root, query, criteriaBuilder) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            predicates.add(criteriaBuilder.isTrue(root.get("isPublished")));
            if (schoolClassId == null) {
                predicates.add(criteriaBuilder.disjunction());
            } else {
                predicates.add(criteriaBuilder.equal(root.get("schoolClass").get("id"), schoolClassId));
            }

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
        if (student.getSchoolClass() == null || exam.getSchoolClass() == null
                || !java.util.Objects.equals(student.getSchoolClass().getId(), exam.getSchoolClass().getId())) {
            throw new SecurityException("Bài thi không được giao cho lớp của bạn");
        }
        LocalDateTime now = LocalDateTime.now();
        if (exam.getTime() != null && now.isBefore(exam.getTime())) {
            throw new IllegalStateException("Bài thi chưa đến thời gian mở");
        }
        if (exam.getTime() != null && exam.getDurationMinutes() != null
                && now.isAfter(exam.getTime().plusMinutes(exam.getDurationMinutes()))) {
            throw new IllegalStateException("Bài thi đã kết thúc");
        }
        return examMapper.entityToResponse(exam);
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
        SchoolClassEntity schoolClass = schoolClassRepository.findById(classId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy lớp học"));
        UserEntity currentUser = currentUserUtils.getCurrentUser();
        if (isTeacher(currentUser) && !teachingAssignmentRepository
                .existsByTeacher_User_IdAndSubject_IdAndSchoolClass_Id(currentUser.getId(), subjectId, classId)) {
            throw new SecurityException("Bạn chưa được phân công dạy môn này tại lớp đã chọn");
        }


        List<QuestionEntity> questions = questionRepository
                .findByIds(questionIds.stream().toList());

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

    private void assertTeacherOwns(ExamEntity exam, String action) {
        UserEntity currentUser = currentUserUtils.getCurrentUser();
        if (isTeacher(currentUser)
                && !java.util.Objects.equals(exam.getCreatedBy(), currentUser.getEmail())) {
            throw new SecurityException("Bạn chỉ được " + action + " đề do mình tạo");
        }
    }
}
