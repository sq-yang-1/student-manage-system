package com.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.JobPost;
import com.student.entity.Unit;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class JobSyncService {

    private final JobPostService jobPostService;
    private final UnitService unitService;

    public JobSyncService(
            JobPostService jobPostService,
            UnitService unitService
    ) {
        this.jobPostService = jobPostService;
        this.unitService = unitService;
    }

    public record JobSyncItem(
            Integer jobId,
            Integer unitId,
            String unitName,
            String title,
            String jobType,
            String city,
            String education,
            Integer salaryMin,
            Integer salaryMax,
            String description,
            Integer status,
            LocalDateTime validFrom,
            LocalDateTime validUntil,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public List<JobSyncItem> listChanges(LocalDateTime updatedSince, Integer unitId, int limit) {
        List<JobPost> jobs = jobPostService.list(new LambdaQueryWrapper<JobPost>()
                        .ge(JobPost::getUpdatedAt, updatedSince)
                        .eq(unitId != null, JobPost::getUnitId, unitId)
                        .orderByAsc(JobPost::getUpdatedAt)
                        .orderByAsc(JobPost::getJobId))
                .stream()
                .limit(Math.max(1, limit))
                .toList();
        return jobs.stream()
                .map(job -> {
                    Unit unit = unitService.getById(job.getUnitId());
                    return new JobSyncItem(
                            job.getJobId(),
                            job.getUnitId(),
                            unit == null ? null : unit.getUnitName(),
                            job.getTitle(),
                            job.getJobType(),
                            job.getCity(),
                            job.getEducation(),
                            job.getSalaryMin(),
                            job.getSalaryMax(),
                            job.getDescription(),
                            job.getStatus(),
                            job.getValidFrom(),
                            job.getValidUntil(),
                            job.getCreatedAt(),
                            job.getUpdatedAt()
                    );
                })
                .toList();
    }
}
