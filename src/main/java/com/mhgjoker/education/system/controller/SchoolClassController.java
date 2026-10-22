package com.mhgjoker.education.system.controller;

import com.mhgjoker.education.system.dto.request.school_class.SchoolClassRequest;
import com.mhgjoker.education.system.service.SchoolClassService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/school_class")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
public class SchoolClassController {

    private final SchoolClassService schoolClassService;

    @GetMapping("/list")
    public ResponseEntity<?> list(@RequestParam(name = "pageNum", required = false, defaultValue = "0") Integer pageNum,
                                  @RequestParam(name = "pageSize", required = false, defaultValue = "5") Integer pageSize) {
        var rs = schoolClassService.list(pageNum, pageSize);
        return ResponseEntity.ok(rs);
    }


    @GetMapping("/detail")
    public ResponseEntity<?> detail(@RequestParam("id") Long id) {
        var rs = schoolClassService.detail(id);
        return ResponseEntity.ok(rs);
    }

    @PostMapping("/save")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> save(@RequestBody SchoolClassRequest request) {
        var rs = schoolClassService.saveOrUpdate(request);
        return ResponseEntity.ok(rs);
    }

    @DeleteMapping("/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> delete(@RequestParam("id") Long id) {
        var rs = schoolClassService.deleteById(id);
        if(!rs){
            return ResponseEntity.internalServerError().build();
        }
        return ResponseEntity.ok("Xoa thanh cong");
    }
}
