package com.mhgjoker.education.system.controller;

import com.mhgjoker.education.system.dto.request.question.QuestionRequest;
import com.mhgjoker.education.system.dto.request.question.SearchQuestionRequest;
import com.mhgjoker.education.system.file.importer.QuestionImporter;
import com.mhgjoker.education.system.service.QuestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.io.ByteArrayOutputStream;
import java.util.List;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.springframework.http.HttpHeaders;

@RestController
@RequestMapping("api/questions")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
public class QuestionController {

    private final QuestionService questionService;
    private final QuestionImporter questionImporter;

    @GetMapping(value = "/template/word", produces = "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
    public ResponseEntity<byte[]> downloadWordTemplate() throws Exception {
        try (XWPFDocument document = new XWPFDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            var title = document.createParagraph(); title.setAlignment(org.apache.poi.xwpf.usermodel.ParagraphAlignment.CENTER);
            var titleRun = title.createRun(); titleRun.setText("MẪU IMPORT CÂU HỎI"); titleRun.setBold(true); titleRun.setFontSize(18); titleRun.setColor("C62828");
            document.createParagraph().createRun().setText("Giữ nguyên hàng tiêu đề. Level: Dễ / Trung bình / Khó. Correct Answer: 1 hoặc 1,3. Công thức đặt giữa $...$.");
            List<String> headers = List.of("Question", "Mark", "Level", "Correct Answer", "Answer 1", "Answer 2", "Answer 3", "Answer 4");
            XWPFTable table = document.createTable(3, headers.size());
            for (int i = 0; i < headers.size(); i++) table.getRow(0).getCell(i).setText(headers.get(i));
            List<List<String>> examples = List.of(
                    List.of("Tính $x$ biết $2x + 4 = 10$", "1", "Dễ", "2", "$x=2$", "$x=3$", "$x=4$", "$x=5$"),
                    List.of("Chọn các số nguyên tố", "1", "Trung bình", "1,3", "2", "4", "5", "6"));
            for (int r = 0; r < examples.size(); r++) for (int c = 0; c < headers.size(); c++) table.getRow(r + 1).getCell(c).setText(examples.get(r).get(c));
            document.write(output);
            return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=mau-import-cau-hoi.docx").body(output.toByteArray());
        }
    }

    @GetMapping("/list")
    public ResponseEntity<?> list(@RequestParam(name = "keyword", required = false) String keyword,
                                  @RequestParam(name = "subjectId", required = false) Long subjectId,
                                  @RequestParam(name = "level", required = false) String level,
                                  @RequestParam(name = "mark", required = false) Integer mark,
                                  @RequestParam(name = "pageNum", required = false, defaultValue = "0") Integer pageNum,
                                  @RequestParam(name = "pageSize", required = false, defaultValue = "5") Integer pageSize) {
        SearchQuestionRequest request = new SearchQuestionRequest(keyword, subjectId, level, mark, pageNum, pageSize);
        var rs = questionService.list(request);
        return ResponseEntity.ok(rs);
    }

    @GetMapping("/detail")
    public ResponseEntity<?> detail(@RequestParam("id") Long id) {
        var rs = questionService.detail(id);
        return ResponseEntity.ok(rs);
    }

    @PostMapping("/save")
    public ResponseEntity<?> save(@RequestBody QuestionRequest request) {
        var rs = questionService.saveOrUpdate(request);
        return ResponseEntity.ok(rs);
    }

    @PostMapping(path = "/import-file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> importFile(@RequestParam("file") MultipartFile file,
                                        @RequestParam("subject") String subject,
                                        @RequestParam("action") String action) throws Exception {
        try {
            String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
            if (!(filename.endsWith(".xlsx") || filename.endsWith(".xls") || filename.endsWith(".docx"))) {
                return ResponseEntity.badRequest().body("Chỉ hỗ trợ file Excel (.xlsx, .xls) hoặc Word (.docx).");
            }
            Map<String, Integer> rs = questionImporter.importFile(subject,action,file);
            var successCount = rs.get("success");
            var totalCount = rs.get("total");
            return ResponseEntity.ok("Import dữ liệu thành công " + successCount + " / " + totalCount);
        }catch (IllegalArgumentException e){
            return ResponseEntity.badRequest().body(e.getMessage());
        }catch (Exception e){
            return ResponseEntity.internalServerError().body("Không thể đọc file import. Vui lòng dùng đúng file mẫu.");
        }
    }

    @DeleteMapping("/delete")
    public ResponseEntity<?> delete(@RequestParam("id") Long id) {
        var rs = questionService.deleteById(id);
        if(!rs){
            return ResponseEntity.internalServerError().build();
        }
        return ResponseEntity.ok("Xoa thanh cong");
    }
}
