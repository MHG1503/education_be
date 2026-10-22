package com.mhgjoker.education.system.file.importer;

import org.junit.jupiter.api.Test;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.ByteArrayOutputStream;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class QuestionImportFileTests {
    @Test void acceptsVietnameseDifficultyLabels() {
        assertEquals("easy", QuestionImportFile.normalizeLevel("Dễ"));
        assertEquals("medium", QuestionImportFile.normalizeLevel("Trung bình"));
        assertEquals("hard", QuestionImportFile.normalizeLevel("Khó"));
    }
    @Test void parsesSingleAndMultipleCorrectAnswers() {
        assertEquals(Set.of("1", "3"), QuestionImportFile.parseCorrectAnswers("1,3"));
        assertEquals(Set.of("1", "2"), QuestionImportFile.parseCorrectAnswers("A; B"));
    }

    @Test void selectsSubjectSheetAndFallsBackForLegacyTemplates() throws Exception {
        byte[] workbookBytes;
        try (var workbook = new XSSFWorkbook(); var output = new ByteArrayOutputStream()) {
            workbook.createSheet("Toán học");
            workbook.createSheet("Vật lý");
            workbook.write(output);
            workbookBytes = output.toByteArray();
        }

        assertEquals("Vật lý", QuestionImporter.findSubjectSheet(workbookBytes, "vat ly"));
        assertNull(QuestionImporter.findSubjectSheet(workbookBytes, "Ngữ văn"));
    }
}
