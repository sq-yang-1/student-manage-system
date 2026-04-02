package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.*;
import com.student.security.AclPermission;
import com.student.security.AclTarget;
import com.student.security.PersonPrincipal;
import com.student.service.*;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/internship-scores")
public class InternshipScoreController {

    private final InternshipScoreService internshipScoreService;
    private final PersonService personService;
    private final UnitService unitService;
    private final ResumeDeliveryService resumeDeliveryService;
    private final AccessGuardService accessGuardService;
    private final NotificationFacadeService notificationFacadeService;
    private final OperationAuditService operationAuditService;
    private final AclService aclService;

    public InternshipScoreController(
            InternshipScoreService internshipScoreService,
            PersonService personService,
            UnitService unitService,
            ResumeDeliveryService resumeDeliveryService,
            AccessGuardService accessGuardService,
            NotificationFacadeService notificationFacadeService,
            OperationAuditService operationAuditService,
            AclService aclService
    ) {
        this.internshipScoreService = internshipScoreService;
        this.personService = personService;
        this.unitService = unitService;
        this.resumeDeliveryService = resumeDeliveryService;
        this.accessGuardService = accessGuardService;
        this.notificationFacadeService = notificationFacadeService;
        this.operationAuditService = operationAuditService;
        this.aclService = aclService;
    }

    public record InternshipScoreResponse(
            Integer scoreId,
            Integer studentId,
            String studentName,
            Integer unitId,
            String unitName,
            Integer attendanceScore,
            Integer skillScore,
            Integer attitudeScore,
            Integer reportScore,
            Double finalScore,
            Integer rank,
            String comment,
            Integer evaluatorPersonId,
            String evaluatorName,
            Integer evaluatorStyle,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record SaveInternshipScoreRequest(
            @NotNull(message = "学生ID不能为空") Integer studentId,
            Integer unitId,
            @NotNull(message = "出勤成绩不能为空") @Min(value = 0, message = "成绩不能小于0") @Max(value = 100, message = "成绩不能大于100") Integer attendanceScore,
            @NotNull(message = "技能成绩不能为空") @Min(value = 0, message = "成绩不能小于0") @Max(value = 100, message = "成绩不能大于100") Integer skillScore,
            @NotNull(message = "态度成绩不能为空") @Min(value = 0, message = "成绩不能小于0") @Max(value = 100, message = "成绩不能大于100") Integer attitudeScore,
            @NotNull(message = "报告成绩不能为空") @Min(value = 0, message = "成绩不能小于0") @Max(value = 100, message = "成绩不能大于100") Integer reportScore,
            @Size(max = 1000, message = "评语最多1000字") String comment
    ) {
    }

    @GetMapping
    public List<InternshipScoreResponse> list(
            @AuthenticationPrincipal PersonPrincipal principal,
            @RequestParam(value = "studentId", required = false) Integer studentId,
            @RequestParam(value = "unitId", required = false) Integer unitId,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "size", required = false, defaultValue = "20") Integer size,
            HttpServletResponse response
    ) {
        Integer viewerId = principal.getPerson().getPersonId();
        Integer viewerStyle = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.INTERNSHIP_SCORE, AclPermission.READ, "无权限查看实习评分列表");

        Unit ownedUnit = viewerStyle != null && viewerStyle == PersonStyle.COMPANY
                ? accessGuardService.requireOwnedUnit(viewerId, "当前企业账号未绑定单位信息")
                : null;

        List<InternshipScore> filtered = accessibleScores(viewerStyle, viewerId, studentId, unitId, ownedUnit);
        List<InternshipScore> sorted = sortScores(filtered);
        Map<Integer, Integer> rankMap = buildRankMap(sorted);
        List<InternshipScoreResponse> paged = paginate(sorted, page, size).stream()
                .map(score -> toResponse(score, rankMap.get(score.getScoreId())))
                .toList();

        writePageHeaders(response, sorted.size(), page, size);
        return paged;
    }

    @GetMapping("/me")
    public List<InternshipScoreResponse> myScores(@AuthenticationPrincipal PersonPrincipal principal) {
        Integer viewerId = principal.getPerson().getPersonId();
        Integer viewerStyle = principal.getPerson().getStyle();
        if (viewerStyle == null || viewerStyle != PersonStyle.STUDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅学生可查看自己的实习评分");
        }

        List<InternshipScore> all = sortScores(internshipScoreService.list());
        Map<Integer, Integer> rankMap = buildRankMap(all);
        return all.stream()
                .filter(score -> viewerId.equals(score.getStudentId()))
                .map(score -> toResponse(score, rankMap.get(score.getScoreId())))
                .toList();
    }

    @PostMapping
    public InternshipScoreResponse save(
            @AuthenticationPrincipal PersonPrincipal principal,
            @Valid @RequestBody SaveInternshipScoreRequest req
    ) {
        Integer viewerId = principal.getPerson().getPersonId();
        Integer viewerStyle = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.INTERNSHIP_SCORE, AclPermission.CREATE, "无权限录入实习评分");

        Person student = accessGuardService.requireStudentPerson(req.studentId(), "评分对象必须是学生");
        Unit unit = resolveTargetUnit(viewerId, viewerStyle, req.unitId(), student.getPersonId());

        InternshipScore score = internshipScoreService.getOne(new LambdaQueryWrapper<InternshipScore>()
                .eq(InternshipScore::getStudentId, student.getPersonId())
                .eq(InternshipScore::getUnitId, unit.getUnitId())
                .last("LIMIT 1"));
        boolean created = score == null;
        if (score == null) {
            score = new InternshipScore();
            score.setStudentId(student.getPersonId());
            score.setUnitId(unit.getUnitId());
            score.setCreatedAt(LocalDateTime.now());
        }

        score.setAttendanceScore(req.attendanceScore());
        score.setSkillScore(req.skillScore());
        score.setAttitudeScore(req.attitudeScore());
        score.setReportScore(req.reportScore());
        score.setFinalScore(weightedScore(req.attendanceScore(), req.skillScore(), req.attitudeScore(), req.reportScore()));
        score.setComment(req.comment());
        score.setEvaluatorPersonId(viewerId);
        score.setEvaluatorStyle(viewerStyle);
        score.setUpdatedAt(LocalDateTime.now());

        if (created) {
            internshipScoreService.save(score);
        } else {
            internshipScoreService.updateById(score);
        }

        Notification notification = new Notification();
        notification.setPersonId(student.getPersonId());
        notification.setType(NotificationType.INTERNSHIP_SCORE_PUBLISHED);
        notification.setTitle("实习评分已更新");
        notification.setContent("你在单位《" + unit.getUnitName() + "》的实习评分已更新，综合成绩为 " + score.getFinalScore());
        notification.setIsRead(0);
        notification.setRefType("InternshipScore");
        notification.setRefId(score.getScoreId());
        notification.setCreatedAt(LocalDateTime.now());
        notificationFacadeService.saveNotification(notification);

        operationAuditService.record(
                viewerId,
                viewerStyle,
                created ? "CREATE_INTERNSHIP_SCORE" : "UPDATE_INTERNSHIP_SCORE",
                "InternshipScore",
                score.getScoreId(),
                "录入实习评分，综合成绩=" + score.getFinalScore()
        );

        List<InternshipScore> rankingBase = sortScores(internshipScoreService.list());
        Map<Integer, Integer> rankMap = buildRankMap(rankingBase);
        return toResponse(score, rankMap.get(score.getScoreId()));
    }

    @DeleteMapping("/{scoreId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("scoreId") Integer scoreId
    ) {
        Integer viewerId = principal.getPerson().getPersonId();
        Integer viewerStyle = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.INTERNSHIP_SCORE, AclPermission.DELETE, "无权限删除实习评分");

        InternshipScore score = internshipScoreService.getById(scoreId);
        if (score == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "实习评分不存在");
        }

        if (viewerStyle != null && viewerStyle == PersonStyle.COMPANY) {
            Unit ownedUnit = accessGuardService.requireOwnedUnit(viewerId, "当前企业账号未绑定单位信息");
            if (!ownedUnit.getUnitId().equals(score.getUnitId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "企业只能删除本单位相关的实习评分");
            }
        }

        internshipScoreService.removeById(scoreId);
        operationAuditService.record(viewerId, viewerStyle, "DELETE_INTERNSHIP_SCORE", "InternshipScore", scoreId, "删除实习评分");
    }

    private Unit resolveTargetUnit(Integer viewerId, Integer viewerStyle, Integer requestedUnitId, Integer studentId) {
        if (viewerStyle != null && (viewerStyle == PersonStyle.ADMIN || viewerStyle == PersonStyle.TEACHER)) {
            if (requestedUnitId == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "管理员或教师录入评分时 unitId 不能为空");
            }
            return accessGuardService.requireUnit(requestedUnitId, "单位不存在");
        }

        Unit ownedUnit = accessGuardService.requireOwnedUnit(viewerId, "当前企业账号未绑定单位信息");
        if (requestedUnitId != null && !ownedUnit.getUnitId().equals(requestedUnitId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "企业只能为本单位录入实习评分");
        }

        long delivered = resumeDeliveryService.count(new LambdaQueryWrapper<ResumeDelivery>()
                .eq(ResumeDelivery::getStudentId, studentId)
                .eq(ResumeDelivery::getUnitId, ownedUnit.getUnitId()));
        if (delivered <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "该学生与当前企业暂无投递关联，无法录入评分");
        }
        return ownedUnit;
    }

    private List<InternshipScore> accessibleScores(Integer viewerStyle, Integer viewerId, Integer studentId, Integer unitId, Unit ownedUnit) {
        LambdaQueryWrapper<InternshipScore> wrapper = new LambdaQueryWrapper<>();
        if (viewerStyle != null && viewerStyle == PersonStyle.COMPANY) {
            wrapper.eq(InternshipScore::getUnitId, ownedUnit.getUnitId());
        }
        if (studentId != null) {
            wrapper.eq(InternshipScore::getStudentId, studentId);
        }
        if (unitId != null) {
            if (viewerStyle != null && viewerStyle == PersonStyle.COMPANY && !ownedUnit.getUnitId().equals(unitId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "企业只能查看本单位的实习评分");
            }
            wrapper.eq(InternshipScore::getUnitId, unitId);
        }
        return internshipScoreService.list(wrapper);
    }

    private InternshipScoreResponse toResponse(InternshipScore score, Integer rank) {
        Person student = personService.getById(score.getStudentId());
        Unit unit = unitService.getById(score.getUnitId());
        Person evaluator = personService.getById(score.getEvaluatorPersonId());
        return new InternshipScoreResponse(
                score.getScoreId(),
                score.getStudentId(),
                student == null ? null : student.getUsername(),
                score.getUnitId(),
                unit == null ? null : unit.getUnitName(),
                score.getAttendanceScore(),
                score.getSkillScore(),
                score.getAttitudeScore(),
                score.getReportScore(),
                score.getFinalScore(),
                rank,
                score.getComment(),
                score.getEvaluatorPersonId(),
                evaluator == null ? null : evaluator.getUsername(),
                score.getEvaluatorStyle(),
                score.getCreatedAt(),
                score.getUpdatedAt()
        );
    }

    private List<InternshipScore> sortScores(List<InternshipScore> scores) {
        return scores.stream()
                .sorted((a, b) -> {
                    double left = a.getFinalScore() == null ? -1D : a.getFinalScore();
                    double right = b.getFinalScore() == null ? -1D : b.getFinalScore();
                    int byScore = Double.compare(right, left);
                    if (byScore != 0) {
                        return byScore;
                    }
                    LocalDateTime ta = a.getUpdatedAt();
                    LocalDateTime tb = b.getUpdatedAt();
                    if (ta == null && tb == null) {
                        return 0;
                    }
                    if (ta == null) {
                        return 1;
                    }
                    if (tb == null) {
                        return -1;
                    }
                    return tb.compareTo(ta);
                })
                .toList();
    }

    private Map<Integer, Integer> buildRankMap(List<InternshipScore> scores) {
        Map<Integer, Integer> rankMap = new HashMap<>();
        int rank = 1;
        for (InternshipScore score : scores) {
            if (score.getScoreId() != null) {
                rankMap.put(score.getScoreId(), rank++);
            }
        }
        return rankMap;
    }

    private double weightedScore(int attendance, int skill, int attitude, int report) {
        return Math.round((attendance * 0.20 + skill * 0.35 + attitude * 0.25 + report * 0.20) * 100D) / 100D;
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
