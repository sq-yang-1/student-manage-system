package com.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.student.entity.JobPost;
import com.student.mapper.JobPostMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class JobPostService extends ServiceImpl<JobPostMapper, JobPost> {

    public List<JobPost> listActiveJobs() {
        return this.list(activeJobWrapper()).stream()
                .sorted((left, right) -> {
                    LocalDateTime rightCreatedAt = right.getCreatedAt();
                    LocalDateTime leftCreatedAt = left.getCreatedAt();
                    if (rightCreatedAt == null && leftCreatedAt == null) {
                        return 0;
                    }
                    if (rightCreatedAt == null) {
                        return -1;
                    }
                    if (leftCreatedAt == null) {
                        return 1;
                    }
                    return rightCreatedAt.compareTo(leftCreatedAt);
                })
                .toList();
    }

    public LambdaQueryWrapper<JobPost> activeJobWrapper() {
        LocalDateTime now = LocalDateTime.now();
        return new LambdaQueryWrapper<JobPost>()
                .eq(JobPost::getStatus, 1)
                .and(wrapper -> wrapper.isNull(JobPost::getValidUntil).or().gt(JobPost::getValidUntil, now))
                .orderByDesc(JobPost::getCreatedAt);
    }

    public boolean isExpired(JobPost job, LocalDateTime now) {
        return job != null
                && job.getStatus() != null
                && job.getStatus() == 1
                && job.getValidUntil() != null
                && !job.getValidUntil().isAfter(now);
    }
}
