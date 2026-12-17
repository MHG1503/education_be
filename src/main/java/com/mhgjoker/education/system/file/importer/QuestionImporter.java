package com.mhgjoker.education.system.file.importer;

import com.mhgjoker.education.system.dto.response.question.QuestionImportRowResponse;
import com.mhgjoker.education.system.entity.OptionEntity;
import com.mhgjoker.education.system.entity.QuestionEntity;
import com.mhgjoker.education.system.entity.SubjectEntity;
import com.mhgjoker.education.system.service.QuestionImageService;
import com.mhgjoker.education.system.service.QuestionService;
import com.mhgjoker.education.system.service.SubjectService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class QuestionImporter {
    private static final int CHUNK_SIZE = 100;

    private final QuestionService questionService;
    private final SubjectService subjectService;
    private final QuestionImageService questionImageService;
    private final WordQuestionImporter wordQuestionImporter;
    private final ExcelQuestionImporter excelQuestionImporter;

    /** Đọc file và trả từng câu kèm lỗi, không lưu gì. */
    public List<QuestionImportRowResponse> preview(String subjectName, MultipartFile file) {
        SubjectEntity subject = subject(subjectName);
        List<ImportedQuestion> questions = read(subjectName, file);
        Set<String> existing = questionService.findExistingContents(subject.getId(),
                questions.stream().map(ImportedQuestion::getContent).filter(Objects::nonNull).distinct().toList());
        Set<String> seen = new HashSet<>();
        List<QuestionImportRowResponse> result = new ArrayList<>();
        for (int index = 0; index < questions.size(); index++) {
            ImportedQuestion question = questions.get(index);
            boolean inBank = existing.contains(question.getContent());
            if (inBank) question.getWarnings().add("Nội dung trùng với câu đã có trong ngân hàng.");
            // Câu hình học hay dùng chung lời dẫn, nên trùng chữ trong file chỉ là lưu ý.
            else if (question.getContent() != null && !seen.add(question.getContent())) question.getWarnings().add("Nội dung trùng với một câu khác trong file.");
            result.add(new QuestionImportRowResponse(index, question.getRow(), question.getContent(), dataUri(question.getImage()),
                    question.getMark(), question.getLevel(),
                    question.getOptions().stream().map(option -> new QuestionImportRowResponse.Option(
                            option.content(), dataUri(option.image()), option.correct())).toList(),
                    List.copyOf(question.getErrors()), List.copyOf(question.getWarnings()), inBank));
        }
        return result;
    }

    public Map<String, Integer> importFile(String subjectName, String action, MultipartFile file, Set<Integer> rows) {
        SubjectEntity subject = subject(subjectName);
        List<ImportedQuestion> questions = read(subjectName, file);
        List<ImportedQuestion> selected = new ArrayList<>();
        int total = 0;
        for (int index = 0; index < questions.size(); index++) {
            if (rows != null && !rows.contains(index)) continue;
            total++;
            if (questions.get(index).isValid()) selected.add(questions.get(index));
        }

        // Câu dùng chung ngữ liệu trỏ tới cùng một ảnh nên chỉ lưu một lần.
        Map<ImportedImage, String> stored = new HashMap<>();
        int success = 0;
        for (int start = 0; start < selected.size(); start += CHUNK_SIZE) {
            List<QuestionEntity> chunk = selected.subList(start, Math.min(start + CHUNK_SIZE, selected.size())).stream()
                    .map(question -> toEntity(question, subject, stored)).toList();
            success += save(chunk, action);
        }
        return Map.of("success", success, "total", total);
    }

    private int save(List<QuestionEntity> chunk, String action) {
        try {
            return ("update".equals(action) ? questionService.updateMany(chunk) : questionService.saveMany(chunk)).size();
        } catch (DataAccessException e) {
            log.warn("Không lưu được lô {} câu: {}", chunk.size(), e.getMostSpecificCause().getMessage());
            return 0;
        }
    }

    private SubjectEntity subject(String subjectName) {
        SubjectEntity subject = subjectService.findBySubjectName(subjectName);
        if (subject == null) throw new IllegalArgumentException("Không tìm thấy môn học " + subjectName + ".");
        questionService.assertCanCreate(subject.getId());
        return subject;
    }

    private List<ImportedQuestion> read(String subjectName, MultipartFile file) {
        String filename = Objects.requireNonNullElse(file.getOriginalFilename(), "").toLowerCase(Locale.ROOT);
        if (!filename.endsWith(".xlsx") && !filename.endsWith(".xls") && !filename.endsWith(".docx")) {
            throw new IllegalArgumentException("Chỉ hỗ trợ file Excel (.xlsx, .xls) hoặc Word (.docx).");
        }
        try {
            return filename.endsWith(".docx") ? wordQuestionImporter.read(file.getInputStream())
                    : excelQuestionImporter.read(file.getBytes(), subjectName);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Không đọc được file import: {}", e.toString());
            throw new IllegalArgumentException("Không đọc được file. Hãy mở lại bằng Excel hoặc Word, lưu đúng định dạng rồi thử lại.", e);
        }
    }

    private QuestionEntity toEntity(ImportedQuestion source, SubjectEntity subject, Map<ImportedImage, String> stored) {
        QuestionEntity question = new QuestionEntity();
        question.setSubject(subject);
        question.setContent(source.getContent());
        question.setImageUrl(store(source.getImage(), stored));
        question.setMark(source.getMark());
        question.setLevel(source.getLevel());
        Set<OptionEntity> options = new LinkedHashSet<>();
        for (ImportedQuestion.Option option : source.getOptions()) {
            options.add(OptionEntity.builder().question(question).content(option.content())
                    .isCorrect(option.correct()).imageUrl(store(option.image(), stored)).build());
        }
        question.setOptions(options);
        return question;
    }

    private String store(ImportedImage image, Map<ImportedImage, String> stored) {
        return image == null ? null : stored.computeIfAbsent(image, questionImageService::store);
    }

    private static String dataUri(ImportedImage image) {
        return image == null ? null : image.toDataUri();
    }
}
