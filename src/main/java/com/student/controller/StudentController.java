package com.student.controller;

import com.student.entity.Student;
import com.student.service.StudentService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/students")
public class StudentController {

    @Resource
    private StudentService studentService;

    @GetMapping
    public List<Student> listStudents() {
        return studentService.listAll();
    }
}

