package com.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.JobPost;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class JobLifecycleService {

    private final JobPostService jobPostService;
    private final OperationAuditService operationAuditService;

    public JobLifecycleService(
            JobPostService jobPostService,
            OperationAuditService operationAuditService
    ) {
        this.jobPostService = jobPostService;
        this.operationAuditService = operationAuditService;
    }

    @Scheduled(cron = "${app.jobs.expire-cron:0 0/10 * * * ?}")
    public void inspectExpiredJobs() {
        expireDueJobs(LocalDateTime.now());
    }

    public int expireDueJobs(LocalDateTime now) {
        List<JobPost> dueJobs = jobPostService.list(new LambdaQueryWrapper<JobPost>()
                        .eq(JobPost::getStatus, 1)
                        .isNotNull(JobPost::getValidUntil)
                        .le(JobPost::getValidUntil, now))
                .stream()
                .filter(job -> jobPostService.isExpired(job, now))
                .toList();
        if (dueJobs.isEmpty()) {
            return 0;
        }

        for (JobPost job : dueJobs) {
            job.setStatus(0);
            job.setUpdatedAt(now);
        }
        jobPostService.updateBatchById(dueJobs);

        for (JobPost job : dueJobs) {
            operationAuditService.record(
                    null,
                    null,
                    "AUTO_EXPIRE_JOB",
                    "JobPost",
                    job.getJobId(),
                    "岗位有效期巡检自动下线"
            );
        }
        return dueJobs.size();
    }
}
