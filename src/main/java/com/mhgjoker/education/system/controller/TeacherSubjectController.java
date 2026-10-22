package com.mhgjoker.education.system.controller;

import com.mhgjoker.education.system.dto.request.teacher_subject.AssignTeacherSubjectRequest;
import com.mhgjoker.education.system.dto.request.teacher_subject.AssignTeacherSubjectsRequest;
import com.mhgjoker.education.system.dto.response.DataResponse;
import com.mhgjoker.education.system.service.TeacherSubjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/teacher-subjects")
@RequiredArgsConstructor
public class TeacherSubjectController {

    private final TeacherSubjectService teacherSubjectService;

    /**
     * Gán 1 môn cho giáo viên
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/assign-subject")
    public ResponseEntity<?> assignSubject(
            @RequestBody AssignTeacherSubjectRequest request
    ) {
        try {
            return ResponseEntity
                    .status(HttpStatus.OK.value())
                    .body(new DataResponse(
                            HttpStatus.OK.value(),
                            teacherSubjectService.assignSubject(request)
                    ));
        }catch (Exception e){
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                    .body(new DataResponse(
                            HttpStatus.INTERNAL_SERVER_ERROR.value(),
                            "Lỗi gán giáo viên vào môn học: " + e.getMessage()
                    ));
        }
    }

    /**
     * Gán nhiều môn cho giáo viên
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/assign-subjects")
    public ResponseEntity<?> assignSubjects(
            @RequestBody AssignTeacherSubjectsRequest request
    ) {
        try {
            var rs = teacherSubjectService.assignSubjects(request);
            return ResponseEntity
                    .status(HttpStatus.OK.value())
                    .body(new DataResponse(
                            HttpStatus.OK.value(),
                            rs
                    ));
        }catch (Exception e) {
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                    .body(new DataResponse(
                            HttpStatus.INTERNAL_SERVER_ERROR.value(),
                            "Lỗi gán danh sách giáo viên vào môn học: " + e.getMessage()
                    ));
        }
    }

    /**
     * Danh sách môn học của giáo viên
     */
    @GetMapping("/teacher/{teacherId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getSubjectsByTeacher(
            @PathVariable Long teacherId
    ) {
        try {
            var rs = teacherSubjectService.getSubjectsByTeacher(teacherId);
            return ResponseEntity
                    .status(HttpStatus.OK.value())
                    .body(new DataResponse(
                            HttpStatus.OK.value(),
                            rs
                    ));
        }catch (Exception e){
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                    .body(new DataResponse(
                            HttpStatus.INTERNAL_SERVER_ERROR.value(),
                            "Lỗi lấy danh sách môn học của giáo viên: " + e.getMessage()
                    ));
        }
    }

    /**
     * Danh sách giáo viên của môn học
     */
    @GetMapping("/subject/{subjectId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getTeachersBySubject(
            @PathVariable Long subjectId
    ) {

        try {
            var rs = teacherSubjectService.getTeachersBySubject(subjectId);
            return ResponseEntity
                    .status(HttpStatus.OK.value())
                    .body(new DataResponse(
                            HttpStatus.OK.value(),
                            rs
                    ));
        }catch (Exception e){
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                    .body(new DataResponse(
                            HttpStatus.INTERNAL_SERVER_ERROR.value(),
                            "Lỗi lấy danh sách giáo viên theo môn học: " + e.getMessage()
                    ));
        }
    }

    /**
     * Xóa phân công môn học
     */
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/remove-subject")
    public ResponseEntity<?> removeSubject(
            @RequestParam Long teacherId,
            @RequestParam Long subjectId
    ) {
        try {
            teacherSubjectService.removeSubject(
                    teacherId,
                    subjectId
            );
            return ResponseEntity
                    .status(HttpStatus.OK.value())
                    .body(new DataResponse(
                            HttpStatus.OK.value(),
                            "Xóa phân công môn học thành công"
                    ));
        }catch (Exception e) {
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                    .body(new DataResponse(
                            HttpStatus.INTERNAL_SERVER_ERROR.value(),
                            "Lỗi xóa phân công môn học " + e.getMessage()
                    ));
        }
    }
}
