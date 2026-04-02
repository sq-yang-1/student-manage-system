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
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/internship-logs")
public class InternshipLogController {

    private final InternshipLogService internshipLogService;
    private final PersonService personService;
    private final UnitService unitService;
    private final ResumeDeliveryService resumeDeliveryService;
    private final AccessGuardService accessGuardService;
    private final OperationAuditService operationAuditService;
    private final AclService aclService;

    public InternshipLogController(
            InternshipLogService internshipLogService,
            PersonService personService,
            UnitService unitService,
            ResumeDeliveryService resumeDeliveryService,
            AccessGuardService accessGuardService,
            OperationAuditService operationAuditService,
            AclService aclService
    ) {
        this.internshipLogService = internshipLogService;
        this.personService = personService;
        this.unitService = unitService;
        this.resumeDeliveryService = resumeDeliveryService;
        this.accessGuardService = accessGuardService;
        this.operationAuditService = operationAuditService;
        this.aclService = aclService;
    }

    public record InternshipLogResponse(
            Integer logId,
            Integer studentId,
            String studentName,
            Integer unitId,
            String unitName,
            LocalDate logDate,
            String title,
            String content,
            Integer workHours,
            Boolean canEdit,
            Boolean canDelete,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
    }

    public record SaveInternshipLogRequest(
            @NotNull(message = "关联单位不能为空")
            Integer unitId,

            @NotNull(message = "日志日期不能为空")
            LocalDate logDate,

            @NotBlank(message = "日志标题不能为空")
            @Size(max = 128, message = "日志标题最多128字")
            String title,

            @NotBlank(message = "日志内容不能为空")
            @Size(max = 4000, message = "日志内容最多4000字")
            String content,

            @Min(value = 0, message = "工时不能小于0")
            @Max(value = 24, message = "工时不能大于24")
            Integer workHours
    ) {
    }

    @GetMapping("/my")
    public List<InternshipLogResponse> myLogs(
            @AuthenticationPrincipal PersonPrincipal principal,
            @RequestParam(value = "unitId", required = false) Integer unitId,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "size", required = false, defaultValue = "20") Integer size,
            HttpServletResponse response
    ) {
        Integer studentId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.INTERNSHIP_LOG, AclPermission.READ, "无权限查看实习日志");
        requireStudent(style, "仅学生可查看自己的实习日志");

        List<InternshipLog> all = internshipLogService.list(buildBaseWrapper(studentId, unitId, null, null));
        List<InternshipLog> paged = paginate(all, page, size);
        writePageHeaders(response, all.size(), page, size);
        return paged.stream().map(log -> toResponse(log, studentId, style)).toList();
    }

    @GetMapping
    public List<InternshipLogResponse> list(
            @AuthenticationPrincipal PersonPrincipal principal,
            @RequestParam(value = "studentId", required = false) Integer studentId,
            @RequestParam(value = "unitId", required = false) Integer unitId,
            @RequestParam(value = "dateFrom", required = false) LocalDate dateFrom,
            @RequestParam(value = "dateTo", required = false) LocalDate dateTo,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "size", required = false, defaultValue = "20") Integer size,
            HttpServletResponse response
    ) {
        Integer viewerId = principal.getPerson().getPersonId();
        Integer viewerStyle = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.INTERNSHIP_LOG, AclPermission.READ, "无权限查看实习日志列表");
        LambdaQueryWrapper<InternshipLog> wrapper;

        if (viewerStyle != null && viewerStyle == PersonStyle.COMPANY) {
            Unit ownedUnit = accessGuardService.requireOwnedUnit(viewerId, "当前企业账号未绑定单位信息");
            if (unitId != null && !ownedUnit.getUnitId().equals(unitId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "企业仅可查看本单位相关实习日志");
            }
            wrapper = buildBaseWrapper(studentId, ownedUnit.getUnitId(), dateFrom, dateTo);
        } else if (viewerStyle != null && (viewerStyle == PersonStyle.ADMIN || viewerStyle == PersonStyle.TEACHER)) {
            wrapper = buildBaseWrapper(studentId, unitId, dateFrom, dateTo);
        } else {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "当前角色无权限查看实习日志列表");
        }

        List<InternshipLog> all = internshipLogService.list(wrapper);
        List<InternshipLog> paged = paginate(all, page, size);
        writePageHeaders(response, all.size(), page, size);
        return paged.stream().map(log -> toResponse(log, viewerId, viewerStyle)).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InternshipLogResponse create(
            @AuthenticationPrincipal PersonPrincipal principal,
            @Valid @RequestBody SaveInternshipLogRequest req
    ) {
        Integer studentId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.INTERNSHIP_LOG, AclPermission.CREATE, "无权限新增实习日志");
        requireStudent(style, "仅学生可新增实习日志");
        validateUnitRelation(studentId, req.unitId());

        InternshipLog log = new InternshipLog();
        log.setStudentId(studentId);
        log.setUnitId(req.unitId());
        log.setLogDate(req.logDate());
        log.setTitle(req.title().trim());
        log.setContent(req.content().trim());
        log.setWorkHours(req.workHours());
        log.setCreatedAt(LocalDateTime.now());
        log.setUpdatedAt(LocalDateTime.now());
        internshipLogService.save(log);

        operationAuditService.record(studentId, style, "CREATE_INTERNSHIP_LOG", "InternshipLog", log.getLogId(), "学生新增实习日志");
        return toResponse(log, studentId, style);
    }

    @PatchMapping("/{logId}")
    public InternshipLogResponse update(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("logId") Integer logId,
            @Valid @RequestBody SaveInternshipLogRequest req
    ) {
        InternshipLog log = requireLog(logId);
        Integer viewerId = principal.getPerson().getPersonId();
        Integer viewerStyle = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.INTERNSHIP_LOG, AclPermission.UPDATE, "无权限修改实习日志");
        requireManagePermission(log, viewerId, viewerStyle, "无权限修改该实习日志");
        validateUnitRelation(log.getStudentId(), req.unitId());

        log.setUnitId(req.unitId());
        log.setLogDate(req.logDate());
        log.setTitle(req.title().trim());
        log.setContent(req.content().trim());
        log.setWorkHours(req.workHours());
        log.setUpdatedAt(LocalDateTime.now());
        internshipLogService.updateById(log);

        operationAuditService.record(viewerId, viewerStyle, "UPDATE_INTERNSHIP_LOG", "InternshipLog", logId, "更新实习日志");
        return toResponse(log, viewerId, viewerStyle);
    }

    @DeleteMapping("/{logId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("logId") Integer logId
    ) {
        InternshipLog log = requireLog(logId);
        Integer viewerId = principal.getPerson().getPersonId();
        Integer viewerStyle = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.INTERNSHIP_LOG, AclPermission.DELETE, "无权限删除实习日志");
        requireManagePermission(log, viewerId, viewerStyle, "无权限删除该实习日志");

        internshipLogService.removeById(logId);
        operationAuditService.record(viewerId, viewerStyle, "DELETE_INTERNSHIP_LOG", "InternshipLog", logId, "删除实习日志");
    }

    private LambdaQueryWrapper<InternshipLog> buildBaseWrapper(Integer studentId, Integer unitId, LocalDate dateFrom, LocalDate dateTo) {
        LambdaQueryWrapper<InternshipLog> wrapper = new LambdaQueryWrapper<InternshipLog>()
                .orderByDesc(InternshipLog::getLogDate)
                .orderByDesc(InternshipLog::getUpdatedAt)
                .orderByDesc(InternshipLog::getLogId);
        if (studentId != null) {
            wrapper.eq(InternshipLog::getStudentId, studentId);
        }
        if (unitId != null) {
            wrapper.eq(InternshipLog::getUnitId, unitId);
        }
        if (dateFrom != null) {
            wrapper.ge(InternshipLog::getLogDate, dateFrom);
        }
        if (dateTo != null) {
            wrapper.le(InternshipLog::getLogDate, dateTo);
        }
        return wrapper;
    }

    private InternshipLog requireLog(Integer logId) {
        InternshipLog log = internshipLogService.getById(logId);
        if (log == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "实习日志不存在");
        }
        return log;
    }

    private void validateUnitRelation(Integer studentId, Integer unitId) {
        if (unitId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "关联单位不能为空");
        }
        Unit unit = accessGuardService.requireUnit(unitId, "关联单位不存在");
        long delivered = resumeDeliveryService.count(new LambdaQueryWrapper<ResumeDelivery>()
                .eq(ResumeDelivery::getStudentId, studentId)
                .eq(ResumeDelivery::getUnitId, unit.getUnitId()));
        if (delivered <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "当前学生与所选单位暂无投递关联，无法记录实习日志");
        }
    }

    private InternshipLogResponse toResponse(InternshipLog log, Integer viewerId, Integer viewerStyle) {
        Person student = personService.getById(log.getStudentId());
        Unit unit = unitService.getById(log.getUnitId());
        boolean canEdit = canEditLog(log, viewerId, viewerStyle);
        boolean canDelete = canDeleteLog(log, viewerId, viewerStyle);
        return new InternshipLogResponse(
                log.getLogId(),
                log.getStudentId(),
                student == null ? null : student.getUsername(),
                log.getUnitId(),
                unit == null ? null : unit.getUnitName(),
                log.getLogDate(),
                log.getTitle(),
                log.getContent(),
                log.getWorkHours(),
                canEdit,
                canDelete,
                log.getCreatedAt(),
                log.getUpdatedAt()
        );
    }

    private void requireStudent(Integer style, String message) {
        if (style == null || style != PersonStyle.STUDENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, message);
        }
    }

    private boolean canManageLog(InternshipLog log, Integer viewerId, Integer viewerStyle) {
        if (viewerStyle == null) {
            return false;
        }
        if (viewerStyle == PersonStyle.ADMIN || viewerStyle == PersonStyle.TEACHER) {
            return true;
        }
        return viewerStyle == PersonStyle.STUDENT && viewerId != null && viewerId.equals(log.getStudentId());
    }

    private boolean canEditLog(InternshipLog log, Integer viewerId, Integer viewerStyle) {
        return canManageLog(log, viewerId, viewerStyle)
                && aclService.hasPermission(viewerId, viewerStyle, AclTarget.INTERNSHIP_LOG, AclPermission.UPDATE);
    }

    private boolean canDeleteLog(InternshipLog log, Integer viewerId, Integer viewerStyle) {
        return canManageLog(log, viewerId, viewerStyle)
                && aclService.hasPermission(viewerId, viewerStyle, AclTarget.INTERNSHIP_LOG, AclPermission.DELETE);
    }

    private void requireManagePermission(InternshipLog log, Integer viewerId, Integer viewerStyle, String message) {
        if (!canManageLog(log, viewerId, viewerStyle)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, message);
        }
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
