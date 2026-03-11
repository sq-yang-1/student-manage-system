package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.*;
import com.student.security.PersonPrincipal;
import com.student.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/jobs")
public class JobController {

    private final JobPostService jobPostService;
    private final UnitService unitService;
    private final GetJobInfoService getJobInfoService;
    private final ResumeDeliveryService resumeDeliveryService;
    private final StudentUnitMessageService messageService;

    public JobController(
            JobPostService jobPostService,
            UnitService unitService,
            GetJobInfoService getJobInfoService,
            ResumeDeliveryService resumeDeliveryService,
            StudentUnitMessageService messageService
    ) {
        this.jobPostService = jobPostService;
        this.unitService = unitService;
        this.getJobInfoService = getJobInfoService;
        this.resumeDeliveryService = resumeDeliveryService;
        this.messageService = messageService;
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

    public record RecommendJobResponse(
            Integer score,
            List<String> reasons,
            JobPostResponse job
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
            @RequestParam(value = "all", required = false, defaultValue = "false") boolean all
    ) {
        LambdaQueryWrapper<JobPost> wrapper = new LambdaQueryWrapper<>();
        if (!all) {
            wrapper.eq(JobPost::getStatus, 1);
        }
        wrapper.orderByDesc(JobPost::getCreatedAt);
        return jobPostService.list(wrapper).stream().map(job -> {
            Unit unit = unitService.getById(job.getUnitId());
            return JobPostResponse.from(job, unit);
        }).toList();
    }

    @GetMapping("/mine")
    public List<JobPostResponse> myJobs(@AuthenticationPrincipal PersonPrincipal principal) {
        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        if (style == null || (style != PersonStyle.COMPANY && style != PersonStyle.ADMIN)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅企业或管理员可查看企业岗位");
        }

        if (style == PersonStyle.ADMIN) {
            return list(true);
        }

        Unit unit = findOwnedUnit(personId);
        return jobPostService.list(new LambdaQueryWrapper<JobPost>()
                        .eq(JobPost::getUnitId, unit.getUnitId())
                        .orderByDesc(JobPost::getCreatedAt))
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
        if (style == null || (style != PersonStyle.COMPANY && style != PersonStyle.ADMIN)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅企业或管理员可发布岗位");
        }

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
            unit = findOwnedUnit(personId);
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
            return;
        }
        if (style != PersonStyle.COMPANY) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅企业或管理员可删除岗位");
        }

        Unit unit = findOwnedUnit(personId);
        if (!unit.getUnitId().equals(job.getUnitId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅可删除本企业岗位");
        }
        jobPostService.removeById(jobId);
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

            String prefCity = pref == null ? null : pref.getWorkCity();
            if (hasText(prefCity) && containsIgnoreCase(job.getCity(), prefCity)) {
                score += 30;
                reasons.add("期望城市匹配");
            }

            String prefType = pref == null ? null : pref.getType();
            if (hasText(prefType) && containsIgnoreCase(job.getJobType(), prefType)) {
                score += 15;
                reasons.add("岗位类型匹配");
            }

            String prefPosition = pref == null ? null : pref.getWorkPosition();
            if (hasText(prefPosition)) {
                int hit = keywordHitScore(prefPosition, job.getTitle(), job.getDescription(), 25);
                if (hit > 0) {
                    score += hit;
                    reasons.add("期望岗位关键词匹配");
                }
            }

            String prefStrong = pref == null ? null : pref.getStrong();
            if (hasText(prefStrong)) {
                int hit = keywordHitScore(prefStrong, job.getDescription(), job.getTitle(), 10);
                if (hit > 0) {
                    score += hit;
                    reasons.add("个人优势关键词匹配");
                }
            }

            String prefWage = pref == null ? null : pref.getWage();
            int wageScore = salaryScore(prefWage, job.getSalaryMin(), job.getSalaryMax());
            if (wageScore > 0) {
                score += wageScore;
                reasons.add("薪资区间接近");
            }

            if (deliveredUnitIds.contains(job.getUnitId())) {
                score += 10;
                reasons.add("你曾向该企业投递过简历");
            }
            if (messagedUnitIds.contains(job.getUnitId())) {
                score += 8;
                reasons.add("你与该企业有历史沟通");
            }
            if (hasText(unit.getUnitType())
                    && deliveredUnitTypes.contains(unit.getUnitType().trim().toLowerCase())) {
                score += 7;
                reasons.add("与历史投递企业类型相似");
            }

            if (job.getCreatedAt() != null) {
                long days = Math.max(0, ChronoUnit.DAYS.between(job.getCreatedAt(), LocalDateTime.now()));
                if (days <= 7) {
                    score += 5;
                    reasons.add("近期发布岗位");
                } else if (days <= 30) {
                    score += 2;
                }
            }

            score = Math.min(score, 100);
            recs.add(new RecommendJobResponse(score, reasons, JobPostResponse.from(job, unit)));
        }

        recs.sort((a, b) -> Integer.compare(b.score(), a.score()));
        if (recs.size() > safeLimit) {
            return recs.subList(0, safeLimit);
        }
        return recs;
    }

    private Unit findOwnedUnit(Integer personId) {
        Unit unit = unitService.getOne(new LambdaQueryWrapper<Unit>()
                .eq(Unit::getOwnerPersonId, personId)
                .last("LIMIT 1"));
        if (unit == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "当前企业账号未绑定单位信息");
        }
        return unit;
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
}
