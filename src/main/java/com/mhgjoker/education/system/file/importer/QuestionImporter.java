package com.mhgjoker.education.system.file.importer;

import com.mhgjoker.education.system.dto.response.question.QuestionResponse;
import com.mhgjoker.education.system.entity.QuestionEntity;
import com.mhgjoker.education.system.service.QuestionService;
import com.mhgjoker.education.system.service.SubjectService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
@RequiredArgsConstructor
@Slf4j
public class QuestionImporter {

    private final QuestionService questionService;
    private final SubjectService subjectService;
    private final WordQuestionImporter wordQuestionImporter;

    public Map<String, Integer> importFile(String subjectName,String action, MultipartFile file) {
        int successCount = 0;
        int totalCount = 0;
        QuestionImportFile questionImporter = getQuestionImporter(action);
        if (questionImporter == null) {
            log.error("Không hỗ trợ ");
            return Map.of(
                    "success",successCount,
                    "total",totalCount
            );
        }
        try {
            String filename = Objects.requireNonNullElse(file.getOriginalFilename(), "").toLowerCase();
            List<QuestionEntity> records;
            if (filename.endsWith(".docx")) {
                records = wordQuestionImporter.read(file.getInputStream());
            } else {
                byte[] workbookBytes = file.getBytes();
                String sheetName = findSubjectSheet(workbookBytes, subjectName);
                records = questionImporter.importFile(new ByteArrayInputStream(workbookBytes), sheetName);
            }

            //NOTE Gan du lieu cua mon hoc cho question
            var subject = subjectService.findBySubjectName(subjectName);
            records.forEach(record -> record.setSubject(subject));

            totalCount = records.size();
            int rowIndex = 1;
            List<QuestionEntity> validQuestions = new ArrayList<>();
            for(var question : records) {
                if(validateRow(question)) {
                    validQuestions.add(question);
                }
            }

            int chunkSize = 100;
            for (int i = 0; i < validQuestions.size(); i += chunkSize) {
                try {
                    int end = Math.min(i + chunkSize, validQuestions.size());
                    List<QuestionEntity> chunk = validQuestions.subList(i, end);
                    List<QuestionResponse> savedItems;

                    if (action.equals("update")) {
                        savedItems = questionService.updateMany(chunk);
                    } else { // append
                        savedItems = questionService.saveMany(chunk);
                    }

                    successCount += savedItems.size();
                } catch (Exception e) {
                    if (e.getMessage().contains("duplicate key")) {
                        continue;// lỗi trùng khoá unique thì bỏ qua
                    } else {
                        log.error("Lỗi khi lưu batch từ dòng {} đến dòng {}: {}", i + 1,
                                Math.min(i + chunkSize, validQuestions.size()), e.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            log.error("Lỗi khi đọc file: {}", e.getMessage());
        } finally {
            try {
                file.getInputStream().close();
            } catch (IOException e) {
                log.error("Lỗi khi đóng InputStream: {}", e.getMessage());
            }
        }
        return Map.of(
                "success",successCount,
                "total",totalCount
        );
    }

    private QuestionImportFile getQuestionImporter(String action) {
          return new QuestionImportFile(action);
    }

    static String findSubjectSheet(byte[] workbookBytes, String subjectName) throws IOException {
        String normalizedSubject = normalizeSheetName(subjectName);
        try (var workbook = WorkbookFactory.create(new ByteArrayInputStream(workbookBytes))) {
            for (int index = 0; index < workbook.getNumberOfSheets(); index++) {
                String sheetName = workbook.getSheetName(index);
                if (normalizeSheetName(sheetName).equals(normalizedSubject)) return sheetName;
            }
        }
        return null;
    }

    private static String normalizeSheetName(String value) {
        if (value == null) return "";
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D');
        return decomposed.replaceAll("[^A-Za-z0-9]", "").toLowerCase();
    }

    private boolean validateRow(QuestionEntity question){
        return StringUtils.hasText(question.getContent())
                && question.getSubject() != null;
    }
}
