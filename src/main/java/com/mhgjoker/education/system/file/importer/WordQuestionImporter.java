package com.mhgjoker.education.system.file.importer;

import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Đọc câu hỏi trong Word: bảng theo file mẫu cũ, hoặc đề soạn tự do "Câu 1. … A. … B. …". */
@Component
public class WordQuestionImporter {

    public List<ImportedQuestion> read(InputStream input) throws Exception {
        try (XWPFDocument document = new XWPFDocument(input)) {
            WordContentReader reader = new WordContentReader(document);
            List<ImportedQuestion> result = new ArrayList<>();
            for (XWPFTable table : document.getTables()) {
                if (QuestionColumns.isHeader(headers(table))) result.addAll(readTable(table, reader));
            }
            if (result.isEmpty()) result = readFreeForm(document, reader);
            if (result.isEmpty()) {
                throw new IllegalArgumentException("Không tìm thấy câu hỏi trong file Word. Mỗi câu cần bắt đầu bằng \"Câu 1.\", các phương án bắt đầu bằng \"A.\", \"B.\"…");
            }
            return result;
        }
    }

    private static List<String> headers(XWPFTable table) {
        return table.getRow(0) == null ? List.of() : table.getRow(0).getTableCells().stream().map(XWPFTableCell::getText).toList();
    }

    private List<ImportedQuestion> readTable(XWPFTable table, WordContentReader reader) {
        QuestionColumns columns = QuestionColumns.of(headers(table));
        List<ImportedQuestion> result = new ArrayList<>();
        for (int index = 1; index < table.getRows().size(); index++) {
            List<WordRichText> cells = table.getRow(index).getTableCells().stream().map(reader::read).toList();
            if (cells.stream().allMatch(cell -> cell.plain().isEmpty() && cell.images().isEmpty())) continue;
            ImportedQuestion question = new ImportedQuestion(index + 1);
            cells.forEach(cell -> question.getErrors().addAll(cell.problems()));
            WordRichText stem = new WordRichText();
            stem.append(cell(cells, columns.question()));
            question.setContent(FormulaContentNormalizer.normalize(stem.plain()));
            stem.append(cell(cells, columns.image()));
            question.setImage(firstImage(stem, question));
            question.setMarkFrom(cell(cells, columns.mark()).plain());
            question.setLevelFrom(cell(cells, columns.level()).plain());
            List<ImportedQuestion.Option> options = columns.answers().stream().map(column -> option(cell(cells, column), question)).toList();
            question.setOptions(options, QuestionImportFile.parseCorrectAnswers(cell(cells, columns.correct()).plain()));
            question.validate();
            result.add(question);
        }
        return result;
    }

    private static WordRichText cell(List<WordRichText> cells, int index) {
        return index >= 0 && index < cells.size() ? cells.get(index) : new WordRichText();
    }

    static ImportedQuestion.Option option(WordRichText text, ImportedQuestion question) {
        return new ImportedQuestion.Option(FormulaContentNormalizer.normalize(text.plain()), false, firstImage(text, question));
    }

    static ImportedImage firstImage(WordRichText text, ImportedQuestion question) {
        if (text.images().size() > 1) {
            question.getWarnings().add("Mỗi câu và mỗi đáp án chỉ giữ một hình, các hình sau bị bỏ qua.");
        }
        return text.images().isEmpty() ? null : text.images().get(0);
    }

    private List<ImportedQuestion> readFreeForm(XWPFDocument document, WordContentReader reader) {
        FreeFormQuestionParser parser = new FreeFormQuestionParser();
        for (IBodyElement element : document.getBodyElements()) {
            if (element instanceof XWPFParagraph paragraph) paragraph(paragraph, reader, parser);
            else if (element instanceof XWPFTable table) table(table, reader, parser);
        }
        return parser.finish();
    }

    private static void paragraph(XWPFParagraph paragraph, WordContentReader reader, FreeFormQuestionParser parser) {
        WordRichText text = reader.read(paragraph);
        String levelText = StringUtils.hasText(text.raw()) ? paragraph.getNumLevelText() : null;
        if (levelText != null) {
            // Số thứ tự tự động của Word không nằm trong nội dung đoạn văn nên phải dựng lại.
            WordRichText numbered = new WordRichText();
            String prefix = parser.prefixFor(levelText, paragraph.getNumFmt());
            if (prefix != null) numbered.append(prefix, false);
            numbered.append(text);
            text = numbered;
        }
        text.lines().forEach(parser::line);
    }

    private static void table(XWPFTable table, WordContentReader reader, FreeFormQuestionParser parser) {
        List<XWPFTableRow> rows = table.getRows();
        List<List<String>> values = rows.stream()
                .map(row -> row.getTableCells().stream().map(cell -> cell.getText().trim()).toList()).toList();
        if (parser.answerTable(values)) return;
        boolean hasOptions = values.stream().flatMap(List::stream).anyMatch(value -> value.matches("(?s)\\*?[A-H]\\s*[.)].*"));
        if (!hasOptions) parser.warn("Bảng trong câu được chuyển thành chữ. Nếu cần giữ bảng, hãy chụp bảng và dán dạng ảnh.");
        for (XWPFTableRow row : rows) {
            if (hasOptions) {
                for (XWPFTableCell cell : row.getTableCells()) {
                    for (XWPFParagraph paragraph : cell.getParagraphs()) paragraph(paragraph, reader, parser);
                }
                continue;
            }
            WordRichText line = new WordRichText();
            for (XWPFTableCell cell : row.getTableCells()) {
                if (!line.raw().isEmpty()) line.append(" | ", false);
                line.append(reader.read(cell));
            }
            line.lines().forEach(parser::line);
        }
    }
}
