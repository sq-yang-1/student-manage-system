package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.*;
import com.student.security.PersonPrincipal;
import com.student.service.*;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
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

    public JobController(
            JobPostService jobPostService,
            UnitService unitService,
            GetJobInfoService getJobInfoService,
            ResumeDeliveryService resumeDeliveryService,
            StudentUnitMessageService messageService,
            AccessGuardService accessGuardService,
            JobBehaviorService jobBehaviorService,
            OperationAuditService operationAuditService
    ) {
        this.jobPostService = jobPostService;
        this.unitService = unitService;
        this.getJobInfoService = getJobInfoService;
        this.resumeDeliveryService = resumeDeliveryService;
        this.messageService = messageService;
        this.accessGuardService = accessGuardService;
        this.jobBehaviorService = jobBehaviorService;
        this.operationAuditService = operationAuditService;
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
            LocalDateTime createdAt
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
                    job.getCreatedAt()
            );
        }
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
            @NotNull(message = "状态不能为空") @Min(0) @Max(1) Integer status
    ) {
    }

    @GetMapping
    public List<JobPostResponse> list(
            @RequestParam(value = "all", required = false, defaultValue = "false") boolean all,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "size", required = false, defaultValue = "20") Integer size,
            HttpServletResponse response
    ) {
        LambdaQueryWrapper<JobPost> wrapper = new LambdaQueryWrapper<>();
        if (!all) {
            wrapper.eq(JobPost::getStatus, 1);
        }
        wrapper.orderByDesc(JobPost::getCreatedAt);
        List<JobPost> allJobs = jobPostService.list(wrapper);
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
        job.setCreatedAt(LocalDateTime.now());
        job.setUpdatedAt(LocalDateTime.now());
        jobPostService.save(job);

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
            jobPostService.removeById(jobId);
            operationAuditService.record(personId, style, "DELETE_JOB", "JobPost", jobId, "管理员删除岗位");
            return;
        }
        if (style != PersonStyle.COMPANY) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅企业或管理员可删除岗位");
        }

        Unit unit = accessGuardService.requireOwnedUnit(personId, "当前企业账号未绑定单位信息");
        if (!unit.getUnitId().equals(job.getUnitId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅可删除本企业岗位");
        }
        jobPostService.removeById(jobId);
        operationAuditService.record(personId, style, "DELETE_JOB", "JobPost", jobId, "企业删除岗位");
    }

    @GetMapping("/recommendations")
    public List<RecommendJobResponse> recommendations(
            @AuthenticationPrincipal PersonPrincipal principal,
            @RequestParam(value = "limit", required = false, defaultValue = "20") Integer limit
    ) {
        Integer style = principal.getPerson().getStyle();
        if (style == null || style != PersonStyle.STUDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅学生可查看推荐岗位");
        }

        Integer studentId = principal.getPerson().getPersonId();
        int safeLimit = Math.max(1, Math.min(limit == null ? 20 : limit, 50));

        GetJobInfo pref = getJobInfoService.getOne(new LambdaQueryWrapper<GetJobInfo>()
                .eq(GetJobInfo::getPersonId, studentId)
                .last("LIMIT 1"));

        Set<Integer> deliveredUnitIds = new HashSet<>();
        resumeDeliveryService.list(new LambdaQueryWrapper<ResumeDelivery>()
                        .eq(ResumeDelivery::getStudentId, studentId))
                .forEach(d -> deliveredUnitIds.add(d.getUnitId()));

        Set<Integer> messagedUnitIds = new HashSet<>();
        messageService.list(new LambdaQueryWrapper<StudentUnitMessage>()
                        .eq(StudentUnitMessage::getStudentId, studentId))
                .forEach(m -> messagedUnitIds.add(m.getUnitId()));

        Set<String> deliveredUnitTypes = new HashSet<>();
        for (Integer unitId : deliveredUnitIds) {
            Unit unit = unitService.getById(unitId);
            if (unit != null && hasText(unit.getUnitType())) {
                deliveredUnitTypes.add(unit.getUnitType().trim().toLowerCase());
            }
        }

        List<JobPost> jobs = jobPostService.list(new LambdaQueryWrapper<JobPost>()
                .eq(JobPost::getStatus, 1)
                .orderByDesc(JobPost::getCreatedAt));

        List<RecommendJobResponse> recs = new ArrayList<>();
        for (JobPost job : jobs) {
            Unit unit = unitService.getById(job.getUnitId());
            if (unit == null) continue;

            int score = 0;
            List<String> reasons = new ArrayList<>();
            List<ReasonWeightResponse> reasonWeights = new ArrayList<>();

            String prefCity = pref == null ? null : pref.getWorkCity();
            if (hasText(prefCity) && containsIgnoreCase(job.getCity(), prefCity)) {
                score += 30;
                reasons.add("期望城市匹配");
                reasonWeights.add(new ReasonWeightResponse("期望城市匹配", 30));
            }

            String prefType = pref == null ? null : pref.getType();
            if (hasText(prefType) && containsIgnoreCase(job.getJobType(), prefType)) {
                score += 15;
                reasons.add("岗位类型匹配");
                reasonWeights.add(new ReasonWeightResponse("岗位类型匹配", 15));
            }

            String prefPosition = pref == null ? null : pref.getWorkPosition();
            if (hasText(prefPosition)) {
                int hit = keywordHitScore(prefPosition, job.getTitle(), job.getDescription(), 25);
                if (hit > 0) {
                    score += hit;
                    reasons.add("期望岗位关键词匹配");
                    reasonWeights.add(new ReasonWeightResponse("期望岗位关键词匹配", hit));
                }
            }

            String prefStrong = pref == null ? null : pref.getStrong();
            if (hasText(prefStrong)) {
                int hit = keywordHitScore(prefStrong, job.getDescription(), job.getTitle(), 10);
                if (hit > 0) {
                    score += hit;
                    reasons.add("个人优势关键词匹配");
                    reasonWeights.add(new ReasonWeightResponse("个人优势关键词匹配", hit));
                }
            }

            String prefWage = pref == null ? null : pref.getWage();
            int wageScore = salaryScore(prefWage, job.getSalaryMin(), job.getSalaryMax());
            if (wageScore > 0) {
                score += wageScore;
                reasons.add("薪资区间接近");
                reasonWeights.add(new ReasonWeightResponse("薪资区间接近", wageScore));
            }

            if (deliveredUnitIds.contains(job.getUnitId())) {
                score += 10;
                reasons.add("你曾向该企业投递过简历");
                reasonWeights.add(new ReasonWeightResponse("你曾向该企业投递过简历", 10));
            }
            if (messagedUnitIds.contains(job.getUnitId())) {
                score += 8;
                reasons.add("你与该企业有历史沟通");
                reasonWeights.add(new ReasonWeightResponse("你与该企业有历史沟通", 8));
            }
            if (hasText(unit.getUnitType())
                    && deliveredUnitTypes.contains(unit.getUnitType().trim().toLowerCase())) {
                score += 7;
                reasons.add("与历史投递企业类型相似");
                reasonWeights.add(new ReasonWeightResponse("与历史投递企业类型相似", 7));
            }

            if (job.getCreatedAt() != null) {
                long days = Math.max(0, ChronoUnit.DAYS.between(job.getCreatedAt(), LocalDateTime.now()));
                if (days <= 7) {
                    score += 5;
                    reasons.add("近期发布岗位");
                    reasonWeights.add(new ReasonWeightResponse("近期发布岗位", 5));
                } else if (days <= 30) {
                    score += 2;
                    reasonWeights.add(new ReasonWeightResponse("近期发布岗位", 2));
                }
            }

            int exposureBonus = behaviorBonus(studentId, job.getJobId(), JobBehaviorType.EXPOSURE, 2);
            if (exposureBonus > 0) {
                score += exposureBonus;
                reasons.add("你近期多次看到该岗位");
                reasonWeights.add(new ReasonWeightResponse("你近期多次看到该岗位", exposureBonus));
            }
            int clickBonus = behaviorBonus(studentId, job.getJobId(), JobBehaviorType.CLICK, 8);
            if (clickBonus > 0) {
                score += clickBonus;
                reasons.add("你曾点击该岗位");
                reasonWeights.add(new ReasonWeightResponse("你曾点击该岗位", clickBonus));
            }
            int deliverBonus = behaviorBonus(studentId, job.getJobId(), JobBehaviorType.DELIVER, 12);
            if (deliverBonus > 0) {
                score += deliverBonus;
                reasons.add("你曾投递该岗位");
                reasonWeights.add(new ReasonWeightResponse("你曾投递该岗位", deliverBonus));
            }

            score = Math.min(score, 100);
            recs.add(new RecommendJobResponse(score, reasons, reasonWeights, JobPostResponse.from(job, unit)));
        }

        recs.sort((a, b) -> Integer.compare(b.score(), a.score()));
        if (recs.size() > safeLimit) {
            return recs.subList(0, safeLimit);
        }
        return recs;
    }

    @PostMapping("/recommendations/exposures")
    @ResponseStatus(HttpStatus.CREATED)
    public void trackExposures(
            @AuthenticationPrincipal PersonPrincipal principal,
            @Valid @RequestBody TrackExposureRequest req
    ) {
        Integer studentId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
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
    }

    @GetMapping("/recommendations/report")
    public RecommendationReportResponse recommendationReport(@AuthenticationPrincipal PersonPrincipal principal) {
        Integer studentId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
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
