package com.mhgjoker.education.system.controller;

import com.mhgjoker.education.system.service.TeacherService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.mhgjoker.education.system.dto.request.teacher.TeacherRequest;

@RestController
@RequestMapping("/api/teachers")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
public class TeacherController {

    private final TeacherService teacherService;

    @GetMapping("/list")
    public ResponseEntity<?> list(
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "pageNum", defaultValue = "0") Integer pageNum,
            @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize
    ) {

        var rs = teacherService.list(
                keyword,
                pageNum,
                pageSize
        );

        return ResponseEntity.ok(rs);
    }

    @GetMapping("/detail")
    public ResponseEntity<?> detail(
            @RequestParam("id") Long id
    ) {

        var rs = teacherService.detail(id);

        return ResponseEntity.ok(rs);
    }

    @PostMapping("/save")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> save(@Valid @RequestBody TeacherRequest request) {
        return ResponseEntity.ok(teacherService.saveOrUpdate(request));
    }

    @DeleteMapping("/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> delete(
            @RequestParam("id") Long id
    ) {

        var rs = teacherService.deleteById(id);

        if (!rs) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok("Xóa thành công");
    }
}
