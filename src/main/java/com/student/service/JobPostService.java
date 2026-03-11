package com.student.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.student.entity.JobPost;
import com.student.mapper.JobPostMapper;
import org.springframework.stereotype.Service;

@Service
public class JobPostService extends ServiceImpl<JobPostMapper, JobPost> {
}
