package com.mhgjoker.education.system.controller;

import com.mhgjoker.education.security.common.utils.CurrentUserUtils;
import com.mhgjoker.education.system.dto.request.exam_result.ExamResultRequest;
import com.mhgjoker.education.system.dto.request.user.ChangePasswordRequest;
import jakarta.validation.Valid;
import com.mhgjoker.education.system.mapper.UserMapper;
import com.mhgjoker.education.system.service.ExamResultService;
import com.mhgjoker.education.system.service.UserService;
import com.mhgjoker.education.system.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/user")
@RequiredArgsConstructor
public class UserController {

    private final CurrentUserUtils currentUserUtils;
    private final ExamResultService examResultService;
    private final UserService userService;
    private final UserMapper userMapper;
    private final StudentService studentService;

    @GetMapping("/list")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<?> list(@RequestParam(name = "id", required = false) Long id,
                                  @RequestParam(name = "fullname", required = false) String fullname,
                                  @RequestParam(name = "username", required = false) String username,
                                  @RequestParam(name = "email", required = false) String email,
                                  @RequestParam(name = "keyword", required = false) String keyword,
                                  @RequestParam(name = "role", required = false) String role,
                                  @RequestParam(name = "pageNum", required = false, defaultValue = "0") Integer pageNum,
                                  @RequestParam(name = "pageSize", required = false, defaultValue = "5") Integer pageSize){
        return ResponseEntity.ok(userService.list(id, fullname, username, email, keyword, role, pageNum,pageSize));
    }

    @GetMapping("/profile")
    public ResponseEntity<?> profile(){
        var user = currentUserUtils.getCurrentUser();
        return ResponseEntity.ok(userMapper.entityToResponse(user));
    }

    @GetMapping("/student-profile")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<?> studentProfile() {
        return ResponseEntity.ok(studentService.getCurrentStudentProfile());
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(currentUserUtils.getCurrentUser(), request.currentPassword(), request.newPassword());
        return ResponseEntity.ok("Đổi mật khẩu thành công");
    }

   @GetMapping("/my_exam_results")
   @PreAuthorize("hasRole('STUDENT')")
   public ResponseEntity<?> myExamResults(@RequestParam(name = "pageNum",required = false,defaultValue = "0") Integer pageNum,
                                          @RequestParam(name = "pageSize", required = false, defaultValue = "5") Integer pageSize){
       var userId = currentUserUtils.getCurrentUserId();

       var examResults = examResultService.listByUserId(userId, pageNum, pageSize);

       return ResponseEntity.ok(examResults);
   }

   @GetMapping("/my_exam_result_detail")
   @PreAuthorize("hasRole('STUDENT')")
   public ResponseEntity<?> myExamResultDetail(@RequestParam("examId") Long examId){
       var userId = currentUserUtils.getCurrentUserId();

       var examResult = examResultService.detailByUserIdAndExamId(userId,examId);

       return ResponseEntity.ok(examResult);
   }

    @PostMapping("/submit_exam")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<?> save(@RequestBody ExamResultRequest request) {
        var user = currentUserUtils.getCurrentUser();
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(examResultService.submitExam(user, request));
    }

    @GetMapping("/submissions/{submissionId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<?> submissionStatus(@PathVariable Long submissionId) {
        return ResponseEntity.ok(examResultService.getSubmissionStatus(
                currentUserUtils.getCurrentUserId(), submissionId));
    }
}
