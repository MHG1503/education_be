package com.mhgjoker.education.system.controller;

import com.mhgjoker.education.system.dto.request.student.AssignStudentClassRequest;
import com.mhgjoker.education.system.dto.request.student.AssignStudentsClassRequest;
import com.mhgjoker.education.system.dto.request.student.RemoveStudentFromClassRequest;
import com.mhgjoker.education.system.dto.request.student.RemoveStudentsFromClassRequest;
import com.mhgjoker.education.system.dto.response.DataResponse;
import com.mhgjoker.education.system.dto.response.student.StudentResponse;
import com.mhgjoker.education.system.entity.PaginatedResponse;
import com.mhgjoker.education.system.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
public class StudentController {

    private final StudentService studentService;

    @GetMapping("/list")
    public PaginatedResponse<StudentResponse> list(
            @RequestParam(name = "classId", required = false) Long classId,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "gender", required = false) String gender,
            @RequestParam(name = "unassigned", defaultValue = "false", required = false) boolean unassigned,
            @RequestParam(name = "pageNum", defaultValue = "0", required = false) Integer pageNum,
            @RequestParam(name = "pageSize", defaultValue = "10", required = false) Integer pageSize
    ) {
        return studentService.list(
                classId,
                keyword,
                gender,
                unassigned,
                pageNum,
                pageSize
        );
    }

    @GetMapping("/detail")
    public ResponseEntity<?> detail(@RequestParam("id") Long id) {
        try {
            var rs = studentService.detail(id);
            return ResponseEntity.status(HttpStatus.OK.value()).body(
                    new DataResponse(
                            HttpStatus.OK.value(),
                            rs)
            );
        }catch (Exception e){
            return ResponseEntity.status(HttpStatus.OK.value()).body(
                    new DataResponse(
                            HttpStatus.INTERNAL_SERVER_ERROR.value(),
                            "Lỗi lấy thông tin chi tiết: " + e.getMessage())
            );
        }
    }

    @GetMapping("/lookup")
    public StudentResponse lookupByCode(@RequestParam("code") String code) {
        return studentService.lookupByCode(code);
    }

    @PostMapping("/save")
    public StudentResponse save(@RequestBody com.mhgjoker.education.system.dto.request.student.StudentRequest request) {
        return studentService.assignAccountLoginToStudent(request);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<?> delete(@RequestParam("id") Long id) {
        return studentService.deleteById(id) ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }

    @PostMapping("/assign-student-class")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> assignStudentClass(@Valid @RequestBody AssignStudentClassRequest request) {
        try {
            studentService.assignStudentToClass(request);
            return ResponseEntity
                    .status(HttpStatus.OK.value())
                    .body(
                            new DataResponse(
                                    HttpStatus.OK.value(),
                                    "Gán thành công học sinh cho lớp học")
                    );
        }catch (Exception e) {
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST.value())
                    .body(
                            new DataResponse(
                                    HttpStatus.INTERNAL_SERVER_ERROR.value(),
                            "Gán học sinh cho lớp học thất bại, lỗi: " + e.getMessage())
                    );
        }
    }

    @PostMapping("/assign-students-class")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> assignStudentsClass(@Valid @RequestBody AssignStudentsClassRequest request) {

        try {
            studentService.assignStudentsToClass(request);
            return ResponseEntity
                    .status(HttpStatus.OK.value())
                    .body(
                            new DataResponse(
                                    HttpStatus.OK.value(),
                                    "Gán thành công danh sách học sinh cho lớp học")
                    );
        }catch (Exception e) {
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                    .body(
                            new DataResponse(
                                    HttpStatus.INTERNAL_SERVER_ERROR.value(),
                                    "Gán ds học sinh cho lớp học thất bại, lỗi: " + e.getMessage())
                    );
        }
    }

    @PostMapping("/remove-student-from-class")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> removeStudentFromClass(@RequestBody RemoveStudentFromClassRequest request) {
        try {
            studentService.removeStudentFromClass(request);;
            return ResponseEntity
                    .status(HttpStatus.OK.value())
                    .body(
                            new DataResponse(
                                    HttpStatus.OK.value(),
                                    "Xóa học sinh ra khỏi lớp học thành công")
                    );
        }catch (Exception e) {
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                    .body(
                            new DataResponse(
                                    HttpStatus.INTERNAL_SERVER_ERROR.value(),
                                    "Xóa học sinh ra khỏi lớp học thất bại: " + e.getMessage())
                    );
        }
    }

    @PostMapping("/remove-students-from-class")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> removeStudentsFromClass(@RequestBody RemoveStudentsFromClassRequest request) {
        try {
            studentService.removeStudentsFromClass(request);;
            return ResponseEntity
                    .status(HttpStatus.OK.value())
                    .body(
                            new DataResponse(
                                    HttpStatus.OK.value(),
                                    "Xóa danh sách học sinh ra khỏi lớp học thành công")
                    );
        }catch (Exception e) {
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                    .body(
                            new DataResponse(
                                    HttpStatus.INTERNAL_SERVER_ERROR.value(),
                                    "Xóa danh sách học sinh ra khỏi lớp học thất bại: " + e.getMessage())
                    );
        }
    }
}
