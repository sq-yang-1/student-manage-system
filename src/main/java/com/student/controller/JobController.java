package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.*;
import com.student.security.AclPermission;
import com.student.security.AclTarget;
import com.student.security.PersonPrincipal;
import com.student.service.*;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/jobs")
public class JobController {

    private final JobPostService jobPostService;
    private final UnitService unitService;
    private final GetJobInfoService getJobInfoService;
    private final ResumeDeliveryService resumeDeliveryService;
    private final StudentUnitMessageService messageService;
    private final AccessGuardService accessGuardService;
    private final JobBehaviorService jobBehaviorService;
    private final OperationAuditService operationAuditService;
    private final RecommendationEngineService recommendationEngineService;
    private final JobSyncService jobSyncService;
    private final AclService aclService;

    public JobController(
            JobPostService jobPostService,
            UnitService unitService,
            GetJobInfoService getJobInfoService,
            ResumeDeliveryService resumeDeliveryService,
            StudentUnitMessageService messageService,
            AccessGuardService accessGuardService,
            JobBehaviorService jobBehaviorService,
            OperationAuditService operationAuditService,
            RecommendationEngineService recommendationEngineService,
            JobSyncService jobSyncService,
            AclService aclService
    ) {
        this.jobPostService = jobPostService;
        this.unitService = unitService;
        this.getJobInfoService = getJobInfoService;
        this.resumeDeliveryService = resumeDeliveryService;
        this.messageService = messageService;
        this.accessGuardService = accessGuardService;
        this.jobBehaviorService = jobBehaviorService;
        this.operationAuditService = operationAuditService;
        this.recommendationEngineService = recommendationEngineService;
        this.jobSyncService = jobSyncService;
        this.aclService = aclService;
    }

    public record JobPostResponse(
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
        public static JobPostResponse from(JobPost job, Unit unit) {
            return new JobPostResponse(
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
        }
    }

    public record JobSyncResponse(
            LocalDateTime syncedAt,
            Integer count,
            List<JobSyncService.JobSyncItem> items
    ) {
    }

    public record ReasonWeightResponse(
            String reason,
            Integer weight
    ) {
    }

    public record RecommendJobResponse(
            Integer score,
            List<String> reasons,
            List<ReasonWeightResponse> reasonWeights,
            JobPostResponse job
    ) {
    }

    public record TrackExposureRequest(
            @NotEmpty(message = "jobIds 不能为空") List<Integer> jobIds
    ) {
    }

    public record TrackBehaviorRequest(
            @NotBlank(message = "行为类型不能为空") String behaviorType,
            String source,
            Integer sourceRank
    ) {
    }

    public record RecommendationReportResponse(
            Long exposures,
            Long clicks,
            Long delivers,
            Double ctr,
            Double cvr,
            List<String> topClickedJobs
    ) {
    }

    public record CreateJobRequest(
            Integer unitId,
            @NotBlank(message = "岗位名称不能为空") @Size(max = 128) String title,
            @Size(max = 64) String jobType,
            @Size(max = 64) String city,
            @Size(max = 64) String education,
            Integer salaryMin,
            Integer salaryMax,
            @Size(max = 2000) String description,
            @NotNull(message = "状态不能为空") @Min(0) @Max(1) Integer status,
            LocalDateTime validFrom,
            LocalDateTime validUntil
    ) {
    }

    @GetMapping
    public List<JobPostResponse> list(
            @RequestParam(value = "all", required = false, defaultValue = "false") boolean all,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "size", required = false, defaultValue = "20") Integer size,
            HttpServletResponse response
    ) {
        List<JobPost> allJobs = all
                ? jobPostService.list(new LambdaQueryWrapper<JobPost>().orderByDesc(JobPost::getCreatedAt))
                : jobPostService.listActiveJobs();
        List<JobPost> paged = paginate(allJobs, page, size);
        writePageHeaders(response, allJobs.size(), page, size);
        return paged.stream().map(job -> {
            Unit unit = unitService.getById(job.getUnitId());
            return JobPostResponse.from(job, unit);
        }).toList();
    }

    @GetMapping("/mine")
    public List<JobPostResponse> myJobs(
            @AuthenticationPrincipal PersonPrincipal principal,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "size", required = false, defaultValue = "20") Integer size,
            HttpServletResponse response
    ) {
        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        accessGuardService.requireCompanyOrAdmin(style, "仅企业或管理员可查看企业岗位");

        if (style == PersonStyle.ADMIN) {
            return list(true, page, size, response);
        }

        Unit unit = accessGuardService.requireOwnedUnit(personId, "当前企业账号未绑定单位信息");
        List<JobPost> allJobs = jobPostService.list(new LambdaQueryWrapper<JobPost>()
                .eq(JobPost::getUnitId, unit.getUnitId())
                .orderByDesc(JobPost::getCreatedAt));
        List<JobPost> paged = paginate(allJobs, page, size);
        writePageHeaders(response, allJobs.size(), page, size);
        return paged
                .stream()
                .map(j -> JobPostResponse.from(j, unit))
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JobPostResponse create(
            @AuthenticationPrincipal PersonPrincipal principal,
            @Valid @RequestBody CreateJobRequest req
    ) {
        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        accessGuardService.requireCompanyOrAdmin(style, "仅企业或管理员可发布岗位");

        Unit unit;
        if (style == PersonStyle.ADMIN) {
            if (req.unitId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "管理员发布岗位时 unitId 不能为空");
            }
            unit = unitService.getById(req.unitId());
            if (unit == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "企业不存在");
            }
        } else {
            unit = accessGuardService.requireOwnedUnit(personId, "当前企业账号未绑定单位信息");
        }

        Integer salaryMin = req.salaryMin();
        Integer salaryMax = req.salaryMax();
        if (salaryMin != null && salaryMax != null && salaryMin > salaryMax) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "薪资区间不合法：最小值不能大于最大值");
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime validFrom = req.validFrom() == null ? now : req.validFrom();
        LocalDateTime validUntil = req.validUntil();
        if (validUntil != null && !validUntil.isAfter(validFrom)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "岗位有效期结束时间必须晚于开始时间");
        }
        if (req.status() != null && req.status() == 1 && validUntil != null && !validUntil.isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "招聘中岗位的有效期结束时间必须晚于当前时间");
        }

        JobPost job = new JobPost();
        job.setUnitId(unit.getUnitId());
        job.setTitle(req.title());
        job.setJobType(req.jobType());
        job.setCity(req.city());
        job.setEducation(req.education());
        job.setSalaryMin(salaryMin);
        job.setSalaryMax(salaryMax);
        job.setDescription(req.description());
        job.setStatus(req.status());
        job.setValidFrom(validFrom);
        job.setValidUntil(validUntil);
        job.setCreatedAt(now);
        job.setUpdatedAt(now);
        jobPostService.save(job);

        operationAuditService.record(personId, style, "CREATE_JOB", "JobPost", job.getJobId(), "新增岗位");
        return JobPostResponse.from(job, unit);
    }

    @DeleteMapping("/{jobId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("jobId") Integer jobId
    ) {
        JobPost job = jobPostService.getById(jobId);
        if (job == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "岗位不存在");
        }

        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        if (style == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限");
        }
        if (style == PersonStyle.ADMIN) {
            logicalDelete(job, personId, style, "管理员删除岗位");
            return;
        }
        if (style != PersonStyle.COMPANY) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅企业或管理员可删除岗位");
        }

        Unit unit = accessGuardService.requireOwnedUnit(personId, "当前企业账号未绑定单位信息");
        if (!unit.getUnitId().equals(job.getUnitId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅可删除本企业岗位");
        }
        logicalDelete(job, personId, style, "企业删除岗位");
    }

    @GetMapping("/sync")
    public JobSyncResponse sync(
            @AuthenticationPrincipal PersonPrincipal principal,
            @RequestParam("updatedSince") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime updatedSince,
            @RequestParam(value = "unitId", required = false) Integer unitId,
            @RequestParam(value = "limit", required = false, defaultValue = "100") Integer limit
    ) {
        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        accessGuardService.requireCompanyOrAdmin(style, "仅企业或管理员可同步岗位信息");

        Integer scopedUnitId = unitId;
        if (style == PersonStyle.COMPANY) {
            Unit ownedUnit = accessGuardService.requireOwnedUnit(personId, "当前企业账号未绑定单位信息");
            scopedUnitId = ownedUnit.getUnitId();
        } else if (scopedUnitId != null) {
            accessGuardService.requireUnit(scopedUnitId, "企业不存在");
        }

        int safeLimit = Math.max(1, Math.min(limit == null ? 100 : limit, 500));
        List<JobSyncService.JobSyncItem> items = jobSyncService.listChanges(updatedSince, scopedUnitId, safeLimit);
        operationAuditService.record(personId, style, "SYNC_JOB_EXPORT", "JobPost", scopedUnitId, "导出岗位增量同步数据");
        return new JobSyncResponse(LocalDateTime.now(), items.size(), items);
    }

    @GetMapping("/recommendations")
    public List<RecommendJobResponse> recommendations(
            @AuthenticationPrincipal PersonPrincipal principal,
            @RequestParam(value = "limit", required = false, defaultValue = "20") Integer limit
    ) {
        Integer style = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.RECOMMENDATION, AclPermission.READ, "无权限查看推荐岗位");
        if (style == null || style != PersonStyle.STUDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅学生可查看推荐岗位");
        }

        Integer studentId = principal.getPerson().getPersonId();
        int safeLimit = Math.max(1, Math.min(limit == null ? 20 : limit, 50));
        return recommendationEngineService.recommendForStudent(studentId, safeLimit).stream()
                .map(item -> new RecommendJobResponse(
                        item.finalScore(),
                        item.reasonWeights().stream().map(RecommendationEngineService.WeightedReason::reason).toList(),
                        item.reasonWeights().stream()
                                .map(reason -> new ReasonWeightResponse(reason.reason(), reason.weight()))
                                .toList(),
                        JobPostResponse.from(item.job(), item.unit())
                ))
                .toList();
    }

    @PostMapping("/recommendations/rebuild")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rebuildRecommendations(@AuthenticationPrincipal PersonPrincipal principal) {
        Integer style = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.RECOMMENDATION, AclPermission.READ, "无权限重建推荐结果");
        if (style == null || style != PersonStyle.STUDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅学生可重建推荐结果");
        }
        recommendationEngineService.rebuildStudentSnapshots(principal.getPerson().getPersonId());
    }

    @PostMapping("/recommendations/exposures")
    @ResponseStatus(HttpStatus.CREATED)
    public void trackExposures(
            @AuthenticationPrincipal PersonPrincipal principal,
            @Valid @RequestBody TrackExposureRequest req
    ) {
        Integer studentId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.RECOMMENDATION, AclPermission.READ, "无权限记录推荐曝光");
        accessGuardService.requireStudentRole(style, "仅学生可记录推荐曝光");

        Set<Integer> dedup = new HashSet<>();
        int rank = 1;
        for (Integer jobId : req.jobIds()) {
            if (jobId == null || !dedup.add(jobId)) {
                continue;
            }
            JobPost job = jobPostService.getById(jobId);
            if (job == null) {
                continue;
            }
            saveJobBehavior(studentId, job, JobBehaviorType.EXPOSURE, "RECOMMEND", rank++);
        }
    }

    @PostMapping("/{jobId}/behavior")
    @ResponseStatus(HttpStatus.CREATED)
    public void trackBehavior(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("jobId") Integer jobId,
            @Valid @RequestBody TrackBehaviorRequest req
    ) {
        Integer studentId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.RECOMMENDATION, AclPermission.READ, "无权限记录岗位行为");
        accessGuardService.requireStudentRole(style, "仅学生可记录岗位行为");

        if (!JobBehaviorType.isValid(req.behaviorType())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "不支持的行为类型");
        }
        JobPost job = jobPostService.getById(jobId);
        if (job == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "岗位不存在");
        }
        saveJobBehavior(
                studentId,
                job,
                req.behaviorType().toUpperCase(),
                hasText(req.source()) ? req.source() : "RECOMMEND",
                req.sourceRank()
        );
        recommendationEngineService.invalidateStudent(studentId);
    }

    @GetMapping("/recommendations/report")
    public RecommendationReportResponse recommendationReport(@AuthenticationPrincipal PersonPrincipal principal) {
        Integer studentId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.RECOMMENDATION, AclPermission.READ, "无权限查看推荐报表");
        accessGuardService.requireStudentRole(style, "仅学生可查看推荐报表");

        long exposures = jobBehaviorService.count(new LambdaQueryWrapper<JobBehavior>()
                .eq(JobBehavior::getStudentId, studentId)
                .eq(JobBehavior::getBehaviorType, JobBehaviorType.EXPOSURE));
        long clicks = jobBehaviorService.count(new LambdaQueryWrapper<JobBehavior>()
                .eq(JobBehavior::getStudentId, studentId)
                .eq(JobBehavior::getBehaviorType, JobBehaviorType.CLICK));
        long delivers = jobBehaviorService.count(new LambdaQueryWrapper<JobBehavior>()
                .eq(JobBehavior::getStudentId, studentId)
                .eq(JobBehavior::getBehaviorType, JobBehaviorType.DELIVER));

        double ctr = exposures <= 0 ? 0D : round2((double) clicks / (double) exposures);
        double cvr = clicks <= 0 ? 0D : round2((double) delivers / (double) clicks);

        Map<Integer, Integer> clickByJob = new HashMap<>();
        jobBehaviorService.list(new LambdaQueryWrapper<JobBehavior>()
                        .eq(JobBehavior::getStudentId, studentId)
                        .eq(JobBehavior::getBehaviorType, JobBehaviorType.CLICK))
                .forEach(b -> {
                    if (b.getJobId() != null) {
                        clickByJob.put(b.getJobId(), clickByJob.getOrDefault(b.getJobId(), 0) + 1);
                    }
                });
        List<Map.Entry<Integer, Integer>> sorted = clickByJob.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(5)
                .toList();

        List<String> topClickedJobs = new ArrayList<>();
        for (Map.Entry<Integer, Integer> entry : sorted) {
            JobPost job = jobPostService.getById(entry.getKey());
            String title = job == null ? ("岗位ID=" + entry.getKey()) : job.getTitle();
            topClickedJobs.add(title + "（点击" + entry.getValue() + "次）");
        }

        return new RecommendationReportResponse(exposures, clicks, delivers, ctr, cvr, topClickedJobs);
    }

    private static boolean hasText(String s) {
        return s != null && !s.trim().isEmpty();
    }

    private void logicalDelete(JobPost job, Integer personId, Integer style, String detail) {
        if (job.getStatus() != null && job.getStatus() == 0) {
            return;
        }
        job.setStatus(0);
        job.setUpdatedAt(LocalDateTime.now());
        jobPostService.updateById(job);
        operationAuditService.record(personId, style, "DELETE_JOB", "JobPost", job.getJobId(), detail);
    }

    private static boolean containsIgnoreCase(String source, String keyword) {
        if (!hasText(source) || !hasText(keyword)) return false;
        return source.toLowerCase().contains(keyword.trim().toLowerCase());
    }

    private static int keywordHitScore(String keywords, String textA, String textB, int cap) {
        String merged = ((textA == null ? "" : textA) + " " + (textB == null ? "" : textB)).toLowerCase();
        if (merged.trim().isEmpty()) return 0;
        String[] tokens = keywords.toLowerCase().split("[,，、;；/\\s]+");
        int hit = 0;
        int total = 0;
        for (String token : tokens) {
            if (!hasText(token)) continue;
            total++;
            if (merged.contains(token.trim())) {
                hit++;
            }
        }
        if (total == 0 || hit == 0) return 0;
        return Math.max(1, cap * hit / total);
    }

    private static int salaryScore(String prefWageText, Integer salaryMin, Integer salaryMax) {
        if (!hasText(prefWageText) || (salaryMin == null && salaryMax == null)) return 0;
        Integer pref = extractFirstInt(prefWageText);
        if (pref == null) return 0;
        int min = salaryMin == null ? 0 : salaryMin;
        int max = salaryMax == null ? min : salaryMax;
        if (min > max) {
            int t = min;
            min = max;
            max = t;
        }
        if (pref >= min && pref <= max) return 15;
        int dist = pref < min ? (min - pref) : (pref - max);
        if (dist <= 1000) return 10;
        if (dist <= 3000) return 6;
        return 0;
    }

    private static Integer extractFirstInt(String text) {
        StringBuilder digits = new StringBuilder();
        boolean inNumber = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isDigit(c)) {
                digits.append(c);
                inNumber = true;
            } else if (inNumber) {
                break;
            }
        }
        if (digits.length() == 0) return null;
        try {
            return Integer.parseInt(digits.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private int behaviorBonus(Integer studentId, Integer jobId, String behaviorType, int cap) {
        long count = jobBehaviorService.count(new LambdaQueryWrapper<JobBehavior>()
                .eq(JobBehavior::getStudentId, studentId)
                .eq(JobBehavior::getJobId, jobId)
                .eq(JobBehavior::getBehaviorType, behaviorType));
        if (count <= 0) {
            return 0;
        }
        return Math.min(cap, (int) count);
    }

    private void saveJobBehavior(Integer studentId, JobPost job, String behaviorType, String source, Integer rank) {
        JobBehavior behavior = new JobBehavior();
        behavior.setStudentId(studentId);
        behavior.setJobId(job.getJobId());
        behavior.setUnitId(job.getUnitId());
        behavior.setBehaviorType(behaviorType);
        behavior.setSource(source);
        behavior.setSourceRank(rank);
        behavior.setCreatedAt(LocalDateTime.now());
        jobBehaviorService.save(behavior);
    }

    private static double round2(double value) {
        return Math.round(value * 10000D) / 100D;
    }

    private <T> List<T> paginate(List<T> source, Integer page, Integer size) {
        if (source == null || source.isEmpty()) {
            return List.of();
        }
        int safePage = page == null ? 1 : Math.max(1, page);
        int safeSize = size == null ? 20 : Math.max(1, Math.min(size, 500));
        int from = (safePage - 1) * safeSize;
        if (from >= source.size()) {
            return List.of();
        }
        int to = Math.min(source.size(), from + safeSize);
        return source.subList(from, to);
    }

    private void writePageHeaders(HttpServletResponse response, int total, Integer page, Integer size) {
        if (response == null) {
            return;
        }
        int safePage = page == null ? 1 : Math.max(1, page);
        int safeSize = size == null ? 20 : Math.max(1, Math.min(size, 500));
        int from = (safePage - 1) * safeSize;
        boolean hasNext = from + safeSize < total;
        response.setHeader("X-Total-Count", String.valueOf(total));
        response.setHeader("X-Page", String.valueOf(safePage));
        response.setHeader("X-Size", String.valueOf(safeSize));
        response.setHeader("X-Has-Next", String.valueOf(hasNext));
    }
}
