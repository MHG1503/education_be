package com.mhgjoker.education.system.controller;

import com.mhgjoker.education.system.dto.request.teaching_assignment.CreateTeachingAssignmentRequest;
import com.mhgjoker.education.system.dto.request.teaching_assignment.CreateTeachingAssignmentsRequest;
import com.mhgjoker.education.system.dto.response.teaching_assignment.TeacherClassResponse;
import com.mhgjoker.education.system.dto.response.teaching_assignment.TeachingAssignmentResponse;
import com.mhgjoker.education.system.service.TeachingAssignmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/teaching-assignments")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
public class TeachingAssignmentController {

    private final TeachingAssignmentService teachingAssignmentService;

    @PostMapping("/create")
    @PreAuthorize("hasRole('ADMIN')")
    public TeachingAssignmentResponse create(
            @RequestBody CreateTeachingAssignmentRequest request
    ) {
        return teachingAssignmentService.create(request);
    }

    @PostMapping("/many")
    @PreAuthorize("hasRole('ADMIN')")
    public List<TeachingAssignmentResponse> createMany(
            @RequestBody CreateTeachingAssignmentsRequest request
    ) {
        return teachingAssignmentService.createMany(request);
    }

    @GetMapping("/list")
    @PreAuthorize("hasRole('ADMIN')")
    public List<TeachingAssignmentResponse> getAll() {
        return teachingAssignmentService.getAll();
    }

    @GetMapping("/mine")
    public List<TeachingAssignmentResponse> getMine() {
        return teachingAssignmentService.getMine();
    }

    @GetMapping("/teacher")
    public List<TeachingAssignmentResponse> getByTeacher(
            @RequestParam("teacherId") Long teacherId
    ) {
        return teachingAssignmentService.getByTeacher(teacherId);
    }

    @GetMapping("/class")
    public List<TeachingAssignmentResponse> getByClass(
            @RequestParam("classId") Long classId
    ) {
        return teachingAssignmentService.getByClass(classId);
    }

    @GetMapping("/subject")
    public List<TeachingAssignmentResponse> getBySubject(
            @RequestParam("subjectId") Long subjectId
    ) {
        return teachingAssignmentService.getBySubject(subjectId);
    }

    @GetMapping("/find_classes_by_teacher")
    public List<TeacherClassResponse> findClassesByTeacher(
            @RequestParam("teacherId") Long teacherId
    ) {
        return teachingAssignmentService.findClassesByTeacher(teacherId);
    }

    @DeleteMapping("/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(
            @RequestParam Long teacherId,
            @RequestParam Long subjectId,
            @RequestParam Long classId
    ) {
        teachingAssignmentService.delete(teacherId, subjectId, classId);
    }

    @GetMapping("/check")
    public boolean checkPermission(
            @RequestParam Long teacherId,
            @RequestParam Long subjectId,
            @RequestParam Long classId
    ) {
        return teachingAssignmentService.canTeacherTeachClassSubject(
                teacherId,
                subjectId,
                classId
        );
    }
}
