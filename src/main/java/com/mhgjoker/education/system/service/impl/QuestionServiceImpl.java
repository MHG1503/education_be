package com.mhgjoker.education.system.service.impl;

import com.mhgjoker.education.system.dto.request.option.OptionRequest;
import com.mhgjoker.education.system.common.PageRequestUtils;
import com.mhgjoker.education.system.common.LevelConst;
import com.mhgjoker.education.system.dto.request.question.QuestionRequest;
import com.mhgjoker.education.system.dto.request.question.SearchQuestionRequest;
import com.mhgjoker.education.system.dto.response.grade.GradeResponse;
import com.mhgjoker.education.system.dto.response.question.QuestionResponse;
import com.mhgjoker.education.system.entity.*;
import com.mhgjoker.education.system.integration.MinioChannel;
import com.mhgjoker.education.system.mapper.QuestionMapper;
import com.mhgjoker.education.system.repository.GradeRepository;
import com.mhgjoker.education.system.repository.QuestionRepository;
import com.mhgjoker.education.system.repository.SubjectRepository;
import com.mhgjoker.education.system.service.QuestionService;
import com.mhgjoker.education.security.common.utils.CurrentUserUtils;
import com.mhgjoker.education.system.repository.TeachingAssignmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuestionServiceImpl implements QuestionService {

    private final QuestionRepository questionRepository;
    private final SubjectRepository subjectRepository;
    private final GradeRepository gradeRepository;
    private final QuestionMapper questionMapper;
    private final MinioChannel minioChannel;
    private final CurrentUserUtils currentUserUtils;
    private final TeachingAssignmentRepository teachingAssignmentRepository;

    @Override
    public PaginatedResponse<QuestionResponse> list(SearchQuestionRequest request) {
        Pageable pageable = PageRequestUtils.newestFirst(request.pageNum, request.pageSize);
        String keyword = request.keyword;
        String level = request.level;
        Integer mark = request.mark;
        Long subjectId = request.subjectId;
        UserEntity currentUser = currentUserUtils.getCurrentUser();
        String createdBy = isTeacher(currentUser) ? currentUser.getEmail() : null;
        var rs = questionRepository.search(keyword, subjectId, level, LevelConst.labelOf(level), mark,
                request.type, createdBy, pageable);

        return new PaginatedResponse<>(
                rs.getContent().stream().map(questionMapper::entityToResponse).toList(),
                rs.getTotalPages(),
                rs.getNumber(),
                rs.getTotalElements()
        );
    }

    @Override
    public QuestionResponse detail(Long id) {
        QuestionEntity question = questionRepository.findById(id).orElse(null);
        if (question != null) assertCanAccess(question);
        return questionMapper.entityToResponse(question);
    }

    @Override
    @Transactional
    public QuestionResponse saveOrUpdate(QuestionRequest request) {
        Long subjectId = request.getSubjectId();
        Long questionId = request.getId();
        String level = request.getLevel();
        String content = request.getContent();
        Integer mark = request.getMark();
        String imageUrl = request.getImageUrl();
        Set<OptionRequest> optionsReq = request.getOptions();

        SubjectEntity subject = subjectRepository
                .findById(subjectId)
                .orElseThrow(() -> new RuntimeException("Khong tim thay mon hoc"));
        assertCanCreate(subjectId);

//        GradeEntity grade = gradeRepository
//                .findById(request.getGradeId())
//                .orElseThrow(() -> new RuntimeException("Không tìm thấy khối học"));


        QuestionEntity question;
        if(questionId == null){
            question = new QuestionEntity();
        }else{
            question = questionRepository
                    .findById(questionId)
                    .orElseThrow(() -> new RuntimeException("Khong tim thay cau hoi"));
            assertCanAccess(question);
        }
//        String folder = subject.getSubjectName() + "/" + grade.getGradeName() + "/" + content;

        question.setSubject(subject);
        question.setLevel(level);
        question.setContent(content);
        question.setMark(mark);
        question.setImageUrl(imageUrl);
        updateOptions(question,optionsReq);
        return questionMapper.entityToResponse(questionRepository.save(question));
    }

    private void updateOptions(QuestionEntity question, Set<OptionRequest> optionsReq) {
        Set<OptionEntity> existingOptions = question.getOptions();

        Map<Long, OptionEntity> existingMap = existingOptions.stream()
                .filter(o -> o.getId() != null)
                .collect(Collectors.toMap(OptionEntity::getId, o -> o));

        Set<OptionEntity> updatedOptions = new LinkedHashSet<>();

        for(OptionRequest req : optionsReq){
            OptionEntity option;
            if(req.getId() != null && existingMap.containsKey(req.getId())){
                option = existingMap.get(req.getId());
                option.setContent(req.getContent());
                option.setIsCorrect(req.getIsCorrect());
                option.setImageUrl(req.getImageUrl());
            } else {
                option = OptionEntity.builder()
                        .content(req.getContent())
                        .isCorrect(req.getIsCorrect())
                        .question(question)
                        .imageUrl(req.getImageUrl())
                        .build();
            }
            updatedOptions.add(option);
        }

        // Set mới cho question
        question.getOptions().clear();
        question.getOptions().addAll(updatedOptions);
    }

    @Override
    public void assertCanCreate(Long subjectId) {
        UserEntity currentUser = currentUserUtils.getCurrentUser();
        if (isTeacher(currentUser) && !teachingAssignmentRepository
                .existsByTeacher_User_IdAndSubject_Id(currentUser.getId(), subjectId)) {
            throw new SecurityException("Bạn chưa được phân công giảng dạy môn học này");
        }
    }

    @Override
    public Set<String> findExistingContents(Long subjectId, Collection<String> contents) {
        if (contents.isEmpty()) return Set.of();
        UserEntity currentUser = currentUserUtils.getCurrentUser();
        return questionRepository.findExistingContents(subjectId, contents, isTeacher(currentUser) ? currentUser.getEmail() : null);
    }

    @Override
    @Transactional
    public boolean deleteById(Long id) {
        boolean isDeleted = false;
        if (questionRepository.existsById(id)) {
            assertCanAccess(questionRepository.findById(id).orElseThrow());
            questionRepository.deleteById(id);
            isDeleted = true;
        }
        return isDeleted;
    }

    private boolean isTeacher(UserEntity user) {
        return user != null && user.getRole() != null && "TEACHER".equals(user.getRole().getName());
    }

    private void assertCanAccess(QuestionEntity question) {
        UserEntity currentUser = currentUserUtils.getCurrentUser();
        if (isTeacher(currentUser) && !Objects.equals(question.getCreatedBy(), currentUser.getEmail())) {
            throw new SecurityException("Bạn chỉ được truy cập câu hỏi do mình đăng");
        }
    }

    @Override
    @Transactional
    public List<QuestionResponse> saveMany(List<QuestionEntity> entities) {
        return questionRepository.saveAll(entities).stream().map(questionMapper::entityToResponse).toList();
    }

    @Override
    @Transactional
    public List<QuestionResponse> updateMany(List<QuestionEntity> entities) {
        return questionRepository.saveAll(entities).stream().map(questionMapper::entityToResponse).toList();
    }
}
