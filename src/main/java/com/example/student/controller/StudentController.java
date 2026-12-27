package com.example.student.controller;

import com.example.student.dto.*;
import com.example.student.service.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@SecurityRequirement(name="bearerAuth")
@Tag(name="Студенты", description="TEACHER — просмотр, ADMIN — управление студентами")
@RequiredArgsConstructor
@RequestMapping("/api/v1/student")
@Slf4j
public class StudentController {
    private final StudentService studentService;

    @Operation(summary="Получить список студентов")
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public StudentResponseList findAll() {
        return studentService.findAll();
    }

    @Operation(summary="Получить контакты студента")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public StudentFullResponse findStudentById(@PathVariable Long id) {
        return studentService.findById(id);
    }

    @Operation(summary="Получить полную информацию о студенте")
    @GetMapping("info/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public StudentFullResponse getFullInfoById(@PathVariable Long id) {
        return studentService.findById(id);
    }

    @Operation(summary="Создать студента")
    @PostMapping("/save")
    @PreAuthorize("hasRole('ADMIN')")
    public StudentResponse createStudent(@RequestBody StudentRequest studentRequest) {
        return studentService.save(studentRequest);
    }

    @Operation(summary="Изменить email и телефон студента")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public StudentResponse updateStudent(@PathVariable Long id, @RequestBody StudentUpdateRequest request) {
        return studentService.update(id, request);
    }

    @Operation(summary="Удалить студента")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteStudentById(@PathVariable Long id) {
        studentService.deleteById(id);
    }
}
