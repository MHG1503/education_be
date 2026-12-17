package com.mhgjoker.education.system.file.importer;

import org.apache.poi.hssf.usermodel.HSSFClientAnchor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.util.Units;
import org.apache.poi.xssf.usermodel.XSSFRichTextString;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.text.Normalizer;
import java.util.*;

/** Đọc bảng câu hỏi trong Excel, gồm cả ảnh đặt trên ô: ảnh ở cột đáp án thuộc đáp án đó, ở cột khác thuộc câu hỏi. */
@Component
public class ExcelQuestionImporter {
    private static final int HEADER_SEARCH_ROWS = 10;
    private static final String CELL_IMAGE = "Ảnh đặt kiểu \"trong ô\" chưa đọc được. Trong Excel, nhấp phải vào ảnh và chọn Place over Cells (Đặt trên ô).";

    public List<ImportedQuestion> read(byte[] bytes, String subjectName) throws IOException {
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            String sheetName = findSubjectSheet(workbook, subjectName);
            Sheet sheet = sheetName == null ? workbook.getSheetAt(0) : workbook.getSheet(sheetName);
            DataFormatter formatter = new DataFormatter(Locale.US);
            formatter.setUseCachedValuesForFormulaCells(true);

            int headerRow = headerRow(sheet, formatter);
            QuestionColumns columns = QuestionColumns.of(cells(sheet.getRow(headerRow), formatter));
            Map<Integer, Map<Integer, List<Shape>>> shapes = shapesByCell(sheet);

            List<ImportedQuestion> result = new ArrayList<>();
            int lastRow = Math.max(sheet.getLastRowNum(), shapes.keySet().stream().mapToInt(Integer::intValue).max().orElse(0));
            for (int index = headerRow + 1; index <= lastRow; index++) {
                ImportedQuestion question = readRow(sheet.getRow(index), index, columns, formatter, shapes.getOrDefault(index, Map.of()));
                if (question != null) result.add(question);
            }
            if (result.isEmpty()) {
                throw new IllegalArgumentException("Sheet \"" + sheet.getSheetName() + "\" chưa có câu hỏi nào. Hãy nhập câu hỏi từ dòng ngay dưới tiêu đề.");
            }
            return result;
        }
    }

    private ImportedQuestion readRow(Row row, int index, QuestionColumns columns, DataFormatter formatter,
                                     Map<Integer, List<Shape>> shapes) {
        ImportedQuestion question = new ImportedQuestion(index + 1);
        String content = text(row, columns.question(), formatter, question);
        String correct = text(row, columns.correct(), formatter, question);
        List<ImportedQuestion.Option> options = new ArrayList<>();
        for (int column : columns.answers()) {
            options.add(new ImportedQuestion.Option(
                    FormulaContentNormalizer.normalize(text(row, column, formatter, question)), false,
                    image(shapes.getOrDefault(column, List.of()), question)));
        }
        List<Shape> questionShapes = new ArrayList<>();
        shapes.forEach((column, items) -> {
            if (!columns.answers().contains(column)) questionShapes.addAll(items);
        });
        question.setImage(image(questionShapes, question));
        if (!StringUtils.hasText(content) && question.getImage() == null && options.stream().allMatch(ImportedQuestion.Option::isBlank)) {
            return null;
        }
        if (columns.image() >= 0) text(row, columns.image(), formatter, question);
        question.setContent(FormulaContentNormalizer.normalize(content));
        question.setMarkFrom(text(row, columns.mark(), formatter, question));
        question.setLevelFrom(text(row, columns.level(), formatter, question));
        question.setOptions(options, QuestionImportFile.parseCorrectAnswers(correct));
        question.validate();
        return question;
    }

    private static ImportedImage image(List<Shape> shapes, ImportedQuestion question) {
        ImportedImage image = null;
        for (Shape shape : shapes) {
            if (!(shape instanceof Picture picture)) {
                question.getErrors().add("Có hình vẽ bằng Shapes chưa đọc được. Hãy cắt hình rồi dán lại dạng Picture.");
                continue;
            }
            Optional<ImportedImage> detected = ImportedImage.detect(picture.getPictureData().getData());
            if (detected.isEmpty()) question.getErrors().add("Có ảnh không hiển thị được trên web. Hãy dùng ảnh PNG hoặc JPG.");
            else if (image != null) question.getWarnings().add("Mỗi câu và mỗi đáp án chỉ giữ một hình, các hình sau bị bỏ qua.");
            else image = detected.get();
        }
        return image;
    }

    private static int headerRow(Sheet sheet, DataFormatter formatter) {
        for (int i = 0; i <= Math.min(sheet.getLastRowNum(), HEADER_SEARCH_ROWS); i++) {
            if (QuestionColumns.isHeader(cells(sheet.getRow(i), formatter))) return i;
        }
        throw new IllegalArgumentException("Sheet \"" + sheet.getSheetName() + "\" không có dòng tiêu đề Question. Hãy dùng đúng file mẫu.");
    }

    private static List<String> cells(Row row, DataFormatter formatter) {
        List<String> values = new ArrayList<>();
        if (row != null) for (int i = 0; i < row.getLastCellNum(); i++) values.add(formatter.formatCellValue(row.getCell(i)));
        return values;
    }

    private static String text(Row row, int column, DataFormatter formatter, ImportedQuestion question) {
        Cell cell = row == null || column < 0 ? null : row.getCell(column);
        if (cell == null) return "";
        CellType type = cell.getCellType() == CellType.FORMULA ? cell.getCachedFormulaResultType() : cell.getCellType();
        if (type == CellType.ERROR) {
            question.getErrors().add(CELL_IMAGE);
            return "";
        }
        if (cell.getCellType() == CellType.STRING && cell.getRichStringCellValue() instanceof XSSFRichTextString rich
                && rich.hasFormatting()) {
            return scripts(rich).trim();
        }
        return formatter.formatCellValue(cell).trim();
    }

    /** Giữ chỉ số trên/dưới người dùng định dạng trong ô, ví dụ x² hoặc H₂O. */
    private static String scripts(XSSFRichTextString rich) {
        StringBuilder result = new StringBuilder();
        for (int run = 0; run < rich.numFormattingRuns(); run++) {
            int start = rich.getIndexOfFormattingRun(run);
            String part = rich.getString().substring(start, start + rich.getLengthOfFormattingRun(run));
            Font font = rich.getFontOfFormattingRun(run);
            short offset = font == null ? Font.SS_NONE : font.getTypeOffset();
            result.append(offset == Font.SS_SUPER ? ScriptText.superscript(part)
                    : offset == Font.SS_SUB ? ScriptText.subscript(part) : part);
        }
        return result.toString();
    }

    private static Map<Integer, Map<Integer, List<Shape>>> shapesByCell(Sheet sheet) {
        Map<Integer, Map<Integer, List<Shape>>> result = new TreeMap<>();
        if (sheet.getDrawingPatriarch() == null) return result;
        for (Object item : sheet.getDrawingPatriarch()) {
            if (!(item instanceof Shape shape) || !(shape.getAnchor() instanceof ClientAnchor anchor)) continue;
            if (shape instanceof Comment) continue;
            result.computeIfAbsent(row(sheet, anchor), key -> new TreeMap<>())
                    .computeIfAbsent(column(sheet, anchor), key -> new ArrayList<>()).add(shape);
        }
        return result;
    }

    // Ảnh kéo tay thường lệch lên ô liền trước; ảnh chỉ lấn nửa dưới của ô đầu thì thuộc ô kế tiếp.
    private static int row(Sheet sheet, ClientAnchor anchor) {
        if (anchor.getRow2() <= anchor.getRow1()) return anchor.getRow1();
        Row row = sheet.getRow(anchor.getRow1());
        double height = anchor instanceof HSSFClientAnchor ? 256
                : Units.toEMU(row == null ? sheet.getDefaultRowHeightInPoints() : row.getHeightInPoints());
        return anchor.getDy1() > height / 2 ? anchor.getRow1() + 1 : anchor.getRow1();
    }

    private static int column(Sheet sheet, ClientAnchor anchor) {
        if (anchor.getCol2() <= anchor.getCol1()) return anchor.getCol1();
        double width = anchor instanceof HSSFClientAnchor ? 1024
                : sheet.getColumnWidthInPixels(anchor.getCol1()) * Units.EMU_PER_PIXEL;
        return anchor.getDx1() > width / 2 ? anchor.getCol1() + 1 : anchor.getCol1();
    }

    static String findSubjectSheet(Workbook workbook, String subjectName) {
        String normalizedSubject = normalizeSheetName(subjectName);
        for (int index = 0; index < workbook.getNumberOfSheets(); index++) {
            String sheetName = workbook.getSheetName(index);
            if (normalizeSheetName(sheetName).equals(normalizedSubject)) return sheetName;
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
}
