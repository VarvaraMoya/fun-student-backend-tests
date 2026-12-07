package com.example.student.service.impl;

import com.example.student.dto.*;
import com.example.student.exception.EntityNotFoundException;
import com.example.student.mapper.StudentMapper;
import com.example.student.model.Student;
import com.example.student.repository.StudentRepository;
import com.example.student.service.StudentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.MessageFormat;

@Service
@RequiredArgsConstructor
@Slf4j
public class StudentServiceImpl implements StudentService {
    private final StudentRepository studentRepository;
    private final StudentMapper studentMapper;

    @Transactional
    @Override
    public StudentResponse save(StudentRequest studentRequest) {
        Student savedStudent = studentRepository.save(studentMapper.requestToStudent(studentRequest));
        log.info("student_created studentId={}", savedStudent.getId());
        return studentMapper.studentToResponse(savedStudent);
    }

    @Transactional(readOnly = true)
    @Override
    public StudentFullResponse findById(Long id) {
        Student student = getStudentById(id);
        log.debug("student_read studentId={}", id);
        return studentMapper.studentToFullResponse(student);
    }

    @Transactional(readOnly = true)
    @Override
    public StudentResponseList findAll() {
        StudentResponseList response = studentMapper.studentListToStudentResponseList(studentRepository.findAll());
        log.debug("students_listed count={}", response.getTotalCount());
        return response;
    }

    @Transactional
    @Override
    public StudentResponse update(Long id, StudentUpdateRequest request) {
        Student existedStudent = getStudentById(id);
        if(request.getPhoneNumber() != null) existedStudent.setPhoneNumber(request.getPhoneNumber());
        if(request.getEmail() != null) existedStudent.setEmail(request.getEmail());
        Student savedStudent = studentRepository.save(existedStudent);
        log.info("student_updated studentId={}", id);
        return studentMapper.studentToResponse(savedStudent);
    }

    @Override
    public void deleteById(Long id) {
        studentRepository.deleteById(id);
        log.info("student_delete_completed studentId={}", id);
    }

    private Student getStudentById(Long id) {
        return studentRepository.findById(id).orElseThrow(()->new EntityNotFoundException(
                MessageFormat.format("Student with ID {0} not found!", id)
        ));
    }
}
