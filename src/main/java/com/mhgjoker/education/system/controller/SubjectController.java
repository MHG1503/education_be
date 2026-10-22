package com.mhgjoker.education.system.controller;

import com.mhgjoker.education.system.dto.request.subject.SubjectRequest;
import com.mhgjoker.education.system.entity.SubjectEntity;
import com.mhgjoker.education.system.mapper.SubjectMapper;
import com.mhgjoker.education.system.service.SubjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/subjects")
@RequiredArgsConstructor
public class SubjectController {

    private final SubjectService subjectService;

    @GetMapping("/list")
    public ResponseEntity<?> list(@RequestParam(name = "pageNum", required = false, defaultValue = "0") Integer pageNum,
                               @RequestParam(name = "pageSize", required = false, defaultValue = "5") Integer pageSize) {
        var rs = subjectService.list(pageNum, pageSize);
        return ResponseEntity.ok(rs);
    }

    @GetMapping("/detail")
    public ResponseEntity<?> detail(@RequestParam("id") Long id) {
        var rs = subjectService.detail(id);
        if(rs != null){
            return ResponseEntity.ok(rs);
        }
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST.value())
                .body(null);
    }

    @PostMapping("/save")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> save(@RequestBody SubjectRequest request) {
        var rs = subjectService.saveOrUpdate(request);
        return ResponseEntity.ok(rs);
    }

    @DeleteMapping("/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> delete(@RequestParam("id") Long id) {
        var rs = subjectService.deleteById(id);
        if(!rs){
            return ResponseEntity.internalServerError().build();
        }
        return ResponseEntity.ok("Xoa thanh cong");
    }
}
