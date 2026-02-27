package com.student.controller;

import com.student.service.StudentService;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/test")
public class TestController {

    public static final Logger logger = LoggerFactory.getLogger(TestController.class);

    @Resource
    private StudentService studentService;

    @GetMapping("/hello")
    public String hello() {
        logger.info("hello world");
        studentService.hello();
        return "hello";
    }
}
