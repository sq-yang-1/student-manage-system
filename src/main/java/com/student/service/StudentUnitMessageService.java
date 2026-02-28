package com.student.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.student.entity.StudentUnitMessage;
import com.student.mapper.StudentUnitMessageMapper;
import org.springframework.stereotype.Service;

@Service
public class StudentUnitMessageService extends ServiceImpl<StudentUnitMessageMapper, StudentUnitMessage> {
}

