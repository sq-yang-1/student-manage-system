package com.student.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.student.entity.Interview;
import com.student.mapper.InterviewMapper;
import org.springframework.stereotype.Service;

@Service
public class InterviewService extends ServiceImpl<InterviewMapper, Interview> {
}
