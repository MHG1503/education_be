package com.mhgjoker.education.system.controller;

import com.mhgjoker.education.system.dto.request.question.QuestionRequest;
import com.mhgjoker.education.system.dto.request.question.SearchQuestionRequest;
import com.mhgjoker.education.system.dto.response.question.QuestionImageResponse;
import com.mhgjoker.education.system.dto.response.question.QuestionImportRowResponse;
import com.mhgjoker.education.system.file.importer.QuestionImporter;
import com.mhgjoker.education.system.file.importer.QuestionTemplateFactory;
import com.mhgjoker.education.system.service.QuestionImageService;
import com.mhgjoker.education.system.service.QuestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.io.IOException;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpHeaders;

@RestController
@RequestMapping("api/questions")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
public class QuestionController {

    private final QuestionService questionService;
    private final QuestionImporter questionImporter;
    private final QuestionImageService questionImageService;
    private final QuestionTemplateFactory questionTemplateFactory;

    @GetMapping(value = "/template/word", produces = "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
    public ResponseEntity<byte[]> downloadWordTemplate() throws Exception {
        return attachment("LEARNOVA_Mau_Cau_Hoi.docx", questionTemplateFactory.word());
    }

    @GetMapping(value = "/template/excel", produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    public ResponseEntity<byte[]> downloadExcelTemplate() throws Exception {
        return attachment("LEARNOVA_Mau_Cau_Hoi.xlsx", questionTemplateFactory.excel());
    }

    private static ResponseEntity<byte[]> attachment(String filename, byte[] body) {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename).body(body);
    }

    @GetMapping("/list")
    public ResponseEntity<?> list(@RequestParam(name = "keyword", required = false) String keyword,
                                  @RequestParam(name = "subjectId", required = false) Long subjectId,
                                  @RequestParam(name = "level", required = false) String level,
                                  @RequestParam(name = "mark", required = false) Integer mark,
                                  @RequestParam(name = "type", required = false) String type,
                                  @RequestParam(name = "pageNum", required = false, defaultValue = "0") Integer pageNum,
                                  @RequestParam(name = "pageSize", required = false, defaultValue = "5") Integer pageSize) {
        SearchQuestionRequest request = new SearchQuestionRequest(keyword, subjectId, level, mark, type, pageNum, pageSize);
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

    @PostMapping(path = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<QuestionImageResponse> uploadImage(@RequestParam("file") MultipartFile file) throws IOException {
        return ResponseEntity.ok(new QuestionImageResponse(questionImageService.upload(file.getBytes())));
    }

    @PostMapping(path = "/import-preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<QuestionImportRowResponse>> previewImport(@RequestParam("file") MultipartFile file,
                                                                         @RequestParam("subject") String subject) {
        return ResponseEntity.ok(questionImporter.preview(subject, file));
    }

    /** {@code rows}: vị trí (từ 0) các câu được chọn ở bước xem trước; bỏ trống để nhập mọi câu hợp lệ. */
    @PostMapping(path = "/import-file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> importFile(@RequestParam("file") MultipartFile file,
                                        @RequestParam("subject") String subject,
                                        @RequestParam("action") String action,
                                        @RequestParam(value = "rows", required = false) Set<Integer> rows) {
        Map<String, Integer> rs = questionImporter.importFile(subject, action, file, rows);
        return ResponseEntity.ok("Import dữ liệu thành công " + rs.get("success") + " / " + rs.get("total"));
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
