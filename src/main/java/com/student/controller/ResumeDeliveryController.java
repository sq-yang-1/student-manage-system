package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.*;
import com.student.security.AclPermission;
import com.student.security.AclTarget;
import com.student.security.PersonPrincipal;
import com.student.service.*;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ResumeDeliveryController {

    private final ResumeDeliveryService resumeDeliveryService;
    private final FilesService filesService;
    private final PersonService personService;
    private final AccessGuardService accessGuardService;
    private final ResumeDeliveryStatusHistoryService historyService;
    private final NotificationService notificationService;
    private final OperationAuditService operationAuditService;
    private final JobPostService jobPostService;
    private final JobBehaviorService jobBehaviorService;
    private final RecommendationEngineService recommendationEngineService;
    private final NotificationFacadeService notificationFacadeService;
    private final AclService aclService;

    @Value("${app.files.upload-dir:uploads}")
    private String uploadDir;

    public ResumeDeliveryController(
            ResumeDeliveryService resumeDeliveryService,
            FilesService filesService,
            PersonService personService,
            AccessGuardService accessGuardService,
            ResumeDeliveryStatusHistoryService historyService,
            NotificationService notificationService,
            OperationAuditService operationAuditService,
            JobPostService jobPostService,
            JobBehaviorService jobBehaviorService,
            RecommendationEngineService recommendationEngineService,
            NotificationFacadeService notificationFacadeService,
            AclService aclService
    ) {
        this.resumeDeliveryService = resumeDeliveryService;
        this.filesService = filesService;
        this.personService = personService;
        this.accessGuardService = accessGuardService;
        this.historyService = historyService;
        this.notificationService = notificationService;
        this.operationAuditService = operationAuditService;
        this.jobPostService = jobPostService;
        this.jobBehaviorService = jobBehaviorService;
        this.recommendationEngineService = recommendationEngineService;
        this.notificationFacadeService = notificationFacadeService;
        this.aclService = aclService;
    }

    public record CreateDeliveryRequest(
            @NotNull(message = "文件ID不能为空") Integer fileId,
            Integer jobId,
            @Size(max = 500, message = "备注最多500字") String note
    ) {
    }

    public record DeliveryResponse(
            Integer deliveryId,
            Integer studentId,
            String studentName,
            Integer unitId,
            Integer fileId,
            String fileName,
            String note,
            Integer status,
            String statusName,
            LocalDateTime createdAt
    ) {
        public static DeliveryResponse from(ResumeDelivery d, Files f, Person p) {
            return new DeliveryResponse(
                    d.getDeliveryId(),
                    d.getStudentId(),
                    p == null ? null : p.getUsername(),
                    d.getUnitId(),
                    d.getFileId(),
                    f == null ? null : f.getFileName(),
                    d.getNote(),
                    d.getStatus(),
                    ResumeDeliveryStatus.labelOf(d.getStatus()),
                    d.getCreatedAt()
            );
        }
    }

    public record UpdateDeliveryStatusRequest(
            @NotNull(message = "状态不能为空") Integer status,
            @Size(max = 500, message = "备注最多500字") String remark
    ) {
    }

    public record DeliveryStatusHistoryResponse(
            Integer historyId,
            Integer deliveryId,
            Integer fromStatus,
            String fromStatusName,
            Integer toStatus,
            String toStatusName,
            Integer operatorPersonId,
            String operatorName,
            Integer operatorStyle,
            String remark,
            LocalDateTime createdAt
    ) {
        public static DeliveryStatusHistoryResponse from(ResumeDeliveryStatusHistory history, Person operator) {
            return new DeliveryStatusHistoryResponse(
                    history.getHistoryId(),
                    history.getDeliveryId(),
                    history.getFromStatus(),
                    ResumeDeliveryStatus.labelOf(history.getFromStatus()),
                    history.getToStatus(),
                    ResumeDeliveryStatus.labelOf(history.getToStatus()),
                    history.getOperatorPersonId(),
                    operator == null ? null : operator.getUsername(),
                    history.getOperatorStyle(),
                    history.getRemark(),
                    history.getCreatedAt()
            );
        }
    }

    @PostMapping("/units/{unitId}/deliveries")
    @ResponseStatus(HttpStatus.CREATED)
    public DeliveryResponse create(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("unitId") Integer unitId,
            @Valid @RequestBody CreateDeliveryRequest req
    ) {
        Integer studentId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.DELIVERY, AclPermission.CREATE, "无权限投递简历");
        accessGuardService.requireStudentRole(style, "仅学生可投递简历");
        accessGuardService.requireUnit(unitId, "企业不存在");

        Files resumeFile = filesService.getOne(new LambdaQueryWrapper<Files>()
                .eq(Files::getFileId, req.fileId())
                .eq(Files::getPersonId, studentId)
                .last("LIMIT 1"));
        if (resumeFile == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "简历文件不存在或不属于当前用户");
        }

        boolean exists = resumeDeliveryService.exists(new LambdaQueryWrapper<ResumeDelivery>()
                .eq(ResumeDelivery::getStudentId, studentId)
                .eq(ResumeDelivery::getUnitId, unitId)
                .eq(ResumeDelivery::getFileId, req.fileId()));
        if (exists) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "该简历已投递给该企业，请勿重复投递");
        }

        ResumeDelivery delivery = new ResumeDelivery();
        delivery.setStudentId(studentId);
        delivery.setUnitId(unitId);
        delivery.setFileId(req.fileId());
        delivery.setNote(req.note());
        delivery.setStatus(ResumeDeliveryStatus.DELIVERING);
        delivery.setCreatedAt(LocalDateTime.now());
        delivery.setUpdatedAt(LocalDateTime.now());
        resumeDeliveryService.save(delivery);
        appendStatusHistory(delivery, null, ResumeDeliveryStatus.DELIVERING, studentId, style, "学生发起投递");
        appendDeliverBehavior(studentId, unitId, req.jobId());
        recommendationEngineService.invalidateStudent(studentId);

        Person student = personService.getById(studentId);
        return DeliveryResponse.from(delivery, resumeFile, student);
    }

    @GetMapping("/deliveries/my")
    public List<DeliveryResponse> myDeliveries(@AuthenticationPrincipal PersonPrincipal principal) {
        Integer studentId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.DELIVERY, AclPermission.READ, "无权限查看投递记录");
        accessGuardService.requireStudentRole(style, "仅学生可查看我的投递");

        Person student = personService.getById(studentId);
        return resumeDeliveryService.list(new LambdaQueryWrapper<ResumeDelivery>()
                        .eq(ResumeDelivery::getStudentId, studentId)
                        .orderByDesc(ResumeDelivery::getCreatedAt))
                .stream()
                .map(d -> {
                    Files f = filesService.getById(d.getFileId());
                    return DeliveryResponse.from(d, f, student);
                })
                .toList();
    }

    @PatchMapping("/deliveries/{deliveryId}/withdraw")
    public DeliveryResponse withdraw(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("deliveryId") Integer deliveryId
    ) {
        ResumeDelivery delivery = requireDelivery(deliveryId);
        Integer studentId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.DELIVERY, AclPermission.UPDATE, "无权限撤回投递记录");
        accessGuardService.requireStudentRole(style, "仅学生可撤回应聘申请");
        if (!studentId.equals(delivery.getStudentId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅可撤回自己的投递记录");
        }
        if (!isStudentMutableStatus(delivery.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "当前投递状态已锁定，无法撤回");
        }

        Integer fromStatus = delivery.getStatus();
        delivery.setStatus(ResumeDeliveryStatus.WITHDRAWN);
        delivery.setUpdatedAt(LocalDateTime.now());
        resumeDeliveryService.updateById(delivery);
        appendStatusHistory(delivery, fromStatus, ResumeDeliveryStatus.WITHDRAWN, studentId, style, "学生撤回投递");
        recommendationEngineService.invalidateStudent(studentId);

        Files f = filesService.getById(delivery.getFileId());
        Person p = personService.getById(delivery.getStudentId());
        return DeliveryResponse.from(delivery, f, p);
    }

    @DeleteMapping("/deliveries/{deliveryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDelivery(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("deliveryId") Integer deliveryId
    ) {
        ResumeDelivery delivery = requireDelivery(deliveryId);
        Integer studentId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.DELIVERY, AclPermission.DELETE, "无权限删除投递记录");
        accessGuardService.requireStudentRole(style, "仅学生可删除投递记录");
        if (!studentId.equals(delivery.getStudentId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅可删除自己的投递记录");
        }
        if (!isStudentDeletableStatus(delivery.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "当前投递记录不可删除，请先撤回或等待流程结束");
        }
        resumeDeliveryService.removeById(deliveryId);
        operationAuditService.record(studentId, style, "DELETE_DELIVERY", "ResumeDelivery", deliveryId, "学生删除投递记录");
        recommendationEngineService.invalidateStudent(studentId);
    }

    @PatchMapping("/deliveries/{deliveryId}/status")
    public DeliveryResponse updateStatus(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("deliveryId") Integer deliveryId,
            @Valid @RequestBody UpdateDeliveryStatusRequest req
    ) {
        ResumeDelivery delivery = requireDelivery(deliveryId);
        Unit unit = accessGuardService.requireUnit(delivery.getUnitId(), "企业不存在");

        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.DELIVERY, AclPermission.UPDATE, "无权限更新投递状态");
        accessGuardService.requireAdminOrUnitOwner(style, personId, unit, "仅管理员或企业所属账号可更新投递状态");

        if (!ResumeDeliveryStatus.isValid(req.status())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "投递状态不合法");
        }
        Integer fromStatus = delivery.getStatus();
        Integer toStatus = req.status();
        if (!isAllowedTransition(fromStatus, toStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "不允许的状态流转");
        }
        if (!toStatus.equals(fromStatus)) {
            delivery.setStatus(toStatus);
            delivery.setUpdatedAt(LocalDateTime.now());
            resumeDeliveryService.updateById(delivery);
            appendStatusHistory(delivery, fromStatus, toStatus, personId, style, req.remark());
            createNotification(
                    delivery.getStudentId(),
                    NotificationType.DELIVERY_STATUS_CHANGED,
                    "投递状态更新",
                    "你的投递状态已更新为：" + ResumeDeliveryStatus.labelOf(toStatus),
                    "DELIVERY",
                    delivery.getDeliveryId()
            );
            operationAuditService.record(
                    personId,
                    style,
                    "DELIVERY_STATUS_CHANGED",
                    "ResumeDelivery",
                    deliveryId,
                    "状态: " + ResumeDeliveryStatus.labelOf(fromStatus) + " -> " + ResumeDeliveryStatus.labelOf(toStatus)
            );
        }

        Files f = filesService.getById(delivery.getFileId());
        Person p = personService.getById(delivery.getStudentId());
        return DeliveryResponse.from(delivery, f, p);
    }

    @GetMapping("/deliveries/{deliveryId}/status-history")
    public List<DeliveryStatusHistoryResponse> statusHistory(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("deliveryId") Integer deliveryId
    ) {
        ResumeDelivery delivery = requireDelivery(deliveryId);
        Unit unit = accessGuardService.requireUnit(delivery.getUnitId(), "企业不存在");

        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.DELIVERY, AclPermission.READ, "无权限查看投递状态历史");
        accessGuardService.requireDeliveryAccess(style, personId, delivery, unit, "无权限查看该投递状态历史");

        return historyService.list(new LambdaQueryWrapper<ResumeDeliveryStatusHistory>()
                        .eq(ResumeDeliveryStatusHistory::getDeliveryId, deliveryId)
                        .orderByAsc(ResumeDeliveryStatusHistory::getCreatedAt)
                        .orderByAsc(ResumeDeliveryStatusHistory::getHistoryId))
                .stream()
                .map(h -> DeliveryStatusHistoryResponse.from(h, personService.getById(h.getOperatorPersonId())))
                .toList();
    }

    @GetMapping("/units/{unitId}/deliveries")
    public List<DeliveryResponse> listByUnit(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("unitId") Integer unitId,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "size", required = false, defaultValue = "20") Integer size,
            HttpServletResponse response
    ) {
        Unit unit = accessGuardService.requireUnit(unitId, "企业不存在");

        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.DELIVERY, AclPermission.READ, "无权限查看投递记录");
        accessGuardService.requireAdminOrUnitOwner(style, personId, unit, "仅管理员或企业所属账号可查看投递记录");

        LambdaQueryWrapper<ResumeDelivery> wrapper = new LambdaQueryWrapper<ResumeDelivery>()
                .eq(ResumeDelivery::getUnitId, unitId)
                .orderByDesc(ResumeDelivery::getCreatedAt);
        if (status != null) {
            if (!ResumeDeliveryStatus.isValid(status)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "投递状态不合法");
            }
            wrapper.eq(ResumeDelivery::getStatus, status);
        }

        List<ResumeDelivery> all = resumeDeliveryService.list(wrapper);
        List<ResumeDelivery> paged = paginate(all, page, size);
        writePageHeaders(response, all.size(), page, size);

        return paged
                .stream()
                .map(d -> {
                    Files f = filesService.getById(d.getFileId());
                    Person p = personService.getById(d.getStudentId());
                    return DeliveryResponse.from(d, f, p);
                })
                .toList();
    }

    @GetMapping("/deliveries/{deliveryId}/resume/download")
    public ResponseEntity<byte[]> downloadDeliveredResume(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("deliveryId") Integer deliveryId
    ) {
        ResumeDelivery delivery = resumeDeliveryService.getById(deliveryId);
        if (delivery == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "投递记录不存在");
        }

        Unit unit = accessGuardService.requireUnit(delivery.getUnitId(), "企业不存在");

        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.DELIVERY, AclPermission.READ, "无权限下载投递简历");
        accessGuardService.requireDeliveryAccess(style, personId, delivery, unit, "无权限下载该简历");

        Files record = filesService.getOne(new LambdaQueryWrapper<Files>()
                .eq(Files::getFileId, delivery.getFileId())
                .eq(Files::getPersonId, delivery.getStudentId())
                .last("LIMIT 1"));
        if (record == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "简历文件不存在");
        }
        if (!StringUtils.hasText(record.getFileUrl())) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "文件路径缺失");
        }

        Path baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path target = baseDir.resolve(record.getFileUrl()).normalize();
        Path studentDir = baseDir.resolve(String.valueOf(delivery.getStudentId())).normalize();
        if (!target.startsWith(studentDir)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限下载该简历");
        }

        byte[] bytes;
        try {
            bytes = java.nio.file.Files.readAllBytes(target);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "文件不存在或无法读取");
        }

        String filename = record.getFileName() == null ? "resume" : record.getFileName();
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replaceAll("\\+", "%20");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded);
        return new ResponseEntity<>(bytes, headers, HttpStatus.OK);
    }

    @GetMapping("/deliveries/{deliveryId}/resume/preview")
    public ResponseEntity<byte[]> previewDeliveredResume(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("deliveryId") Integer deliveryId
    ) {
        ResumeDelivery delivery = resumeDeliveryService.getById(deliveryId);
        if (delivery == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "投递记录不存在");
        }

        Unit unit = accessGuardService.requireUnit(delivery.getUnitId(), "企业不存在");

        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        aclService.requirePermission(principal, AclTarget.DELIVERY, AclPermission.READ, "无权限查看投递简历");
        accessGuardService.requireDeliveryAccess(style, personId, delivery, unit, "无权限查看该简历");

        Files record = filesService.getOne(new LambdaQueryWrapper<Files>()
                .eq(Files::getFileId, delivery.getFileId())
                .eq(Files::getPersonId, delivery.getStudentId())
                .last("LIMIT 1"));
        if (record == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "简历文件不存在");
        }
        if (!StringUtils.hasText(record.getFileUrl())) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "文件路径缺失");
        }

        Path baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path target = baseDir.resolve(record.getFileUrl()).normalize();
        Path studentDir = baseDir.resolve(String.valueOf(delivery.getStudentId())).normalize();
        if (!target.startsWith(studentDir)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限查看该简历");
        }

        byte[] bytes;
        try {
            bytes = java.nio.file.Files.readAllBytes(target);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "文件不存在或无法读取");
        }

        String filename = record.getFileName() == null ? "resume" : record.getFileName();
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replaceAll("\\+", "%20");

        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        try {
            String detected = java.nio.file.Files.probeContentType(target);
            if (StringUtils.hasText(detected)) {
                mediaType = MediaType.parseMediaType(detected);
            }
        } catch (Exception ignored) {
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename*=UTF-8''" + encoded);
        return new ResponseEntity<>(bytes, headers, HttpStatus.OK);
    }

    private ResumeDelivery requireDelivery(Integer deliveryId) {
        ResumeDelivery delivery = resumeDeliveryService.getById(deliveryId);
        if (delivery == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "投递记录不存在");
        }
        return delivery;
    }

    private void appendStatusHistory(
            ResumeDelivery delivery,
            Integer fromStatus,
            Integer toStatus,
            Integer operatorPersonId,
            Integer operatorStyle,
            String remark
    ) {
        ResumeDeliveryStatusHistory history = new ResumeDeliveryStatusHistory();
        history.setDeliveryId(delivery.getDeliveryId());
        history.setFromStatus(fromStatus);
        history.setToStatus(toStatus);
        history.setOperatorPersonId(operatorPersonId);
        history.setOperatorStyle(operatorStyle);
        history.setRemark(remark);
        history.setCreatedAt(LocalDateTime.now());
        historyService.save(history);
    }

    private boolean isAllowedTransition(Integer fromStatus, Integer toStatus) {
        if (fromStatus == null) {
            return toStatus != null;
        }
        if (fromStatus.equals(toStatus)) {
            return true;
        }
        return switch (fromStatus) {
            case ResumeDeliveryStatus.DELIVERING ->
                    toStatus == ResumeDeliveryStatus.VIEWED
                            || toStatus == ResumeDeliveryStatus.REJECTED
                            || toStatus == ResumeDeliveryStatus.WITHDRAWN;
            case ResumeDeliveryStatus.VIEWED ->
                    toStatus == ResumeDeliveryStatus.INTERVIEWING
                            || toStatus == ResumeDeliveryStatus.REJECTED
                            || toStatus == ResumeDeliveryStatus.WITHDRAWN;
            case ResumeDeliveryStatus.INTERVIEWING ->
                    toStatus == ResumeDeliveryStatus.HIRED || toStatus == ResumeDeliveryStatus.REJECTED;
            case ResumeDeliveryStatus.HIRED, ResumeDeliveryStatus.REJECTED, ResumeDeliveryStatus.WITHDRAWN -> false;
            default -> false;
        };
    }

    private void createNotification(
            Integer personId,
            String type,
            String title,
            String content,
            String refType,
            Integer refId
    ) {
        if (personId == null) {
            return;
        }
        Notification n = new Notification();
        n.setPersonId(personId);
        n.setType(type);
        n.setTitle(title);
        n.setContent(content);
        n.setIsRead(0);
        n.setRefType(refType);
        n.setRefId(refId);
        n.setCreatedAt(LocalDateTime.now());
        notificationFacadeService.saveNotification(n);
    }

    private void appendDeliverBehavior(Integer studentId, Integer unitId, Integer jobId) {
        JobBehavior behavior = new JobBehavior();
        behavior.setStudentId(studentId);
        behavior.setUnitId(unitId);
        behavior.setBehaviorType(JobBehaviorType.DELIVER);
        behavior.setSource("DELIVERY");
        behavior.setCreatedAt(LocalDateTime.now());

        if (jobId != null) {
            JobPost job = jobPostService.getById(jobId);
            if (job != null && unitId.equals(job.getUnitId())) {
                behavior.setJobId(jobId);
            }
        }
        jobBehaviorService.save(behavior);
    }

    private boolean isStudentMutableStatus(Integer status) {
        return status != null
                && status != ResumeDeliveryStatus.INTERVIEWING
                && status != ResumeDeliveryStatus.HIRED
                && status != ResumeDeliveryStatus.WITHDRAWN;
    }

    private boolean isStudentDeletableStatus(Integer status) {
        return status != null
                && (status == ResumeDeliveryStatus.DELIVERING
                || status == ResumeDeliveryStatus.REJECTED
                || status == ResumeDeliveryStatus.WITHDRAWN);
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
