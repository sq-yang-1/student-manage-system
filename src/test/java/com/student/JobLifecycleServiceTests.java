package com.student;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.student.entity.JobPost;
import com.student.service.JobLifecycleService;
import com.student.service.JobPostService;
import com.student.service.OperationAuditService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JobLifecycleServiceTests {

    @Test
    void expire_due_jobs_should_offline_and_audit() {
        StubJobPostService jobPostService = new StubJobPostService();
        StubOperationAuditService operationAuditService = new StubOperationAuditService();
        JobLifecycleService service = new JobLifecycleService(jobPostService, operationAuditService);

        JobPost job = new JobPost();
        job.setJobId(11);
        job.setStatus(1);
        job.setValidUntil(LocalDateTime.of(2026, 3, 26, 9, 0));
        jobPostService.jobs = List.of(job);

        int count = service.expireDueJobs(LocalDateTime.of(2026, 3, 26, 10, 0));

        assertEquals(1, count);
        assertEquals(0, job.getStatus());
        assertEquals(1, jobPostService.updatedJobs.size());
        assertEquals(11, operationAuditService.targetIds.get(0));
        assertEquals("AUTO_EXPIRE_JOB", operationAuditService.actions.get(0));
    }

    private static class StubJobPostService extends JobPostService {

        private List<JobPost> jobs = List.of();
        private List<JobPost> updatedJobs = new ArrayList<>();

        @Override
        public List<JobPost> list(Wrapper<JobPost> queryWrapper) {
            return jobs;
        }

        @Override
        public boolean isExpired(JobPost job, LocalDateTime now) {
            return super.isExpired(job, now);
        }

        @Override
        public boolean updateBatchById(Collection<JobPost> entityList) {
            updatedJobs = new ArrayList<>(entityList);
            return true;
        }
    }

    private static class StubOperationAuditService extends OperationAuditService {

        private final List<String> actions = new ArrayList<>();
        private final List<Integer> targetIds = new ArrayList<>();

        @Override
        public void record(
                Integer operatorPersonId,
                Integer operatorStyle,
                String action,
                String targetType,
                Integer targetId,
                String detail
        ) {
            actions.add(action);
            targetIds.add(targetId);
        }
    }
}
