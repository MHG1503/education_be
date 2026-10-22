package com.mhgjoker.education.system.file.importer;

import com.mhgjoker.education.system.entity.OptionEntity;
import com.mhgjoker.education.system.entity.QuestionEntity;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.InputStream;
import java.util.*;

@Component
public class WordQuestionImporter {
    public List<QuestionEntity> read(InputStream input) throws Exception {
        try (XWPFDocument document = new XWPFDocument(input)) {
            if (document.getTables().isEmpty()) throw new IllegalArgumentException("File Word phải có bảng câu hỏi theo đúng file mẫu.");
            XWPFTable table = document.getTables().get(0);
            if (table.getRows().size() < 2) throw new IllegalArgumentException("File Word chưa có câu hỏi để import.");
            List<String> headers = table.getRow(0).getTableCells().stream().map(c -> c.getText().trim()).toList();
            requireHeaders(headers);
            List<QuestionEntity> result = new ArrayList<>();
            for (int rowIndex = 1; rowIndex < table.getRows().size(); rowIndex++) {
                var cells = table.getRow(rowIndex).getTableCells();
                String questionText = value(cells, headers.indexOf("Question"));
                if (!StringUtils.hasText(questionText)) continue;
                QuestionEntity question = new QuestionEntity();
                question.setContent(FormulaContentNormalizer.normalize(questionText));
                question.setMark(parseMark(value(cells, headers.indexOf("Mark"))));
                question.setLevel(QuestionImportFile.normalizeLevel(value(cells, headers.indexOf("Level"))));
                Set<String> correct = QuestionImportFile.parseCorrectAnswers(value(cells, headers.indexOf("Correct Answer")));
                Set<OptionEntity> options = new LinkedHashSet<>();
                for (int i = 1; i <= 8; i++) {
                    int column = headers.indexOf("Answer " + i);
                    if (column < 0) break;
                    String content = value(cells, column);
                    if (!StringUtils.hasText(content)) continue;
                    OptionEntity option = new OptionEntity();
                    option.setContent(FormulaContentNormalizer.normalize(content));
                    option.setIsCorrect(correct.contains(String.valueOf(i)));
                    option.setQuestion(question);
                    options.add(option);
                }
                if (options.size() < 2 || correct.isEmpty()) throw new IllegalArgumentException("Dòng " + (rowIndex + 1) + " cần ít nhất 2 đáp án và đáp án đúng hợp lệ.");
                question.setOptions(options);
                result.add(question);
            }
            return result;
        }
    }

    private void requireHeaders(List<String> headers) {
        for (String required : List.of("Question", "Mark", "Level", "Correct Answer", "Answer 1", "Answer 2"))
            if (!headers.contains(required)) throw new IllegalArgumentException("Thiếu cột bắt buộc: " + required);
    }
    private String value(List<org.apache.poi.xwpf.usermodel.XWPFTableCell> cells, int index) { return index >= 0 && index < cells.size() ? cells.get(index).getText().trim() : ""; }
    private int parseMark(String value) { try { return Math.max(1, Integer.parseInt(value)); } catch (Exception ignored) { return 1; } }
}
