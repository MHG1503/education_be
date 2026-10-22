package com.mhgjoker.education.system.controller;

import com.mhgjoker.education.system.dto.request.exam.AssignQuestionRequest;
import com.mhgjoker.education.system.dto.request.exam.ExamRequest;
import com.mhgjoker.education.system.dto.request.exam.RemoveQuestionRequest;
import com.mhgjoker.education.system.service.ExamService;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/exams")
@RequiredArgsConstructor
public class ExamController {

    private final ExamService examService;

    @GetMapping("/list")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> list(@RequestParam(name = "pageNum",required = false, defaultValue = "0") Integer pageNum,
                                  @RequestParam(name = "pageSize", required = false, defaultValue = "5") Integer pageSize) {
        var rs = examService.list(pageNum, pageSize);
        return ResponseEntity.ok(rs);
    }

    @GetMapping("/available")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<?> available(
            @RequestParam(name = "pageNum", required = false, defaultValue = "0") Integer pageNum,
            @RequestParam(name = "pageSize", required = false, defaultValue = "20") Integer pageSize,
            @RequestParam(name = "subjectId", required = false) Long subjectId,
            @RequestParam(name = "keyword", required = false) String keyword) {
        return ResponseEntity.ok(examService.listAvailable(pageNum, pageSize, subjectId, keyword));
    }

    @GetMapping("/detail")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> detail(@RequestParam("id") Long id) {
        var rs = examService.detail(id);
        return ResponseEntity.ok(rs);
    }

    @GetMapping("/available/detail")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<?> availableDetail(@RequestParam("id") Long id) {
        return ResponseEntity.ok(examService.detailAvailable(id));
    }

    @PostMapping("/save")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> save(@Valid @RequestBody ExamRequest request) {
        var rs = examService.saveOrUpdate(request);
        return ResponseEntity.ok(rs);
    }

    @PostMapping("/assign-question")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> assignQuestion(@RequestBody AssignQuestionRequest request) {
        examService.assignQuestions(request);
        return ResponseEntity.ok("Gan thanh cong cau hoi vao bai thi");
    }

    @PostMapping("/remove-question")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> removeQuestion(@RequestBody RemoveQuestionRequest request) {
        examService.removeQuestions(request);
        return ResponseEntity.ok("Xoa thanh cong cau hoi ra khoi bai thi");
    }

    @DeleteMapping("/delete")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> delete(@RequestParam("id") Long id) {
        var rs = examService.deleteById(id);
        if(!rs){
            return ResponseEntity.internalServerError().build();
        }
        return ResponseEntity.ok("Xoa thanh cong");
    }

}
