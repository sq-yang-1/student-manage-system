package com.student.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.student.entity.Student;
import com.student.mapper.StudentMapper;

import jakarta.annotation.Resource;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StudentService extends ServiceImpl<StudentMapper, Student> {

    @Resource
    private StudentMapper studentMapper;

    public void hello() {
        System.out.println("hello");
        List<Student> students = listAll();
        for (Student student : students) {
            System.out.println(student.getName());
        }
    }

    public List<Student> listAll() {
        return this.list();
    }
}