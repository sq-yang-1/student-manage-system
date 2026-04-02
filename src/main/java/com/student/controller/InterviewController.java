package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.*;
import com.student.security.PersonPrincipal;
import com.student.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class InterviewController {

    private final InterviewService interviewService;
    private final ResumeDeliveryService resumeDeliveryService;
    private final AccessGuardService accessGuardService;
    private final PersonService personService;
    private final NotificationFacadeService notificationFacadeService;
    private final OperationAuditService operationAuditService;

    public InterviewController(
            InterviewService interviewService,
            ResumeDeliveryService resumeDeliveryService,
            AccessGuardService accessGuardService,
            PersonService personService,
            NotificationFacadeService notificationFacadeService,
            OperationAuditService operationAuditService
    ) {
        this.interviewService = interviewService;
        this.resumeDeliveryService = resumeDeliveryService;
        this.accessGuardService = accessGuardService;
        this.personService = personService;
        this.notificationFacadeService = notificationFacadeService;
        this.operationAuditService = operationAuditService;
    }

    public record CreateInterviewRequest(
            @NotNull(message = "面试时间不能为空") LocalDateTime interviewTime,
            @NotBlank(message = "面试地点不能为空") @Size(max = 255, message = "面试地点最多255字") String location,
            @Size(max = 500, message = "备注最多500字") String note
    ) {
    }

    public record InterviewResponse(
            Integer interviewId,
            Integer deliveryId,
            Integer unitId,
            Integer studentId,
            String studentName,
            LocalDateTime interviewTime,
            String location,
            String note,
            Integer status,
            String statusName,
            LocalDateTime studentAckAt,
            LocalDateTime createdAt
    ) {
        public static InterviewResponse from(Interview i, Person student) {
            return new InterviewResponse(
                    i.getInterviewId(),
                    i.getDeliveryId(),
                    i.getUnitId(),
                    i.getStudentId(),
                    student == null ? null : student.getUsername(),
                    i.getInterviewTime(),
                    i.getLocation(),
                    i.getNote(),
                    i.getStatus(),
                    InterviewStatus.labelOf(i.getStatus()),
                    i.getStudentAckAt(),
                    i.getCreatedAt()
            );
        }
    }

    @PostMapping("/deliveries/{deliveryId}/interviews")
    @ResponseStatus(HttpStatus.CREATED)
    public InterviewResponse create(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("deliveryId") Integer deliveryId,
            @Valid @RequestBody CreateInterviewRequest req
    ) {
        ResumeDelivery delivery = requireDelivery(deliveryId);
        Unit unit = accessGuardService.requireUnit(delivery.getUnitId(), "企业不存在");

        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        accessGuardService.requireAdminOrUnitOwner(style, personId, unit, "仅管理员或企业所属账号可安排面试");

        Interview interview = new Interview();
        interview.setDeliveryId(deliveryId);
        interview.setUnitId(delivery.getUnitId());
        interview.setStudentId(delivery.getStudentId());
        interview.setInterviewTime(req.interviewTime());
        interview.setLocation(req.location());
        interview.setNote(req.note());
        interview.setStatus(InterviewStatus.SCHEDULED);
        interview.setCreatedAt(LocalDateTime.now());
        interview.setUpdatedAt(LocalDateTime.now());
        interviewService.save(interview);

        createNotification(
                delivery.getStudentId(),
                NotificationType.NEW_INTERVIEW,
                "收到新的面试安排",
                "面试时间：" + req.interviewTime() + "，地点：" + req.location(),
                "INTERVIEW",
                interview.getInterviewId()
        );

        Person student = personService.getById(delivery.getStudentId());
        return InterviewResponse.from(interview, student);
    }

    @GetMapping("/deliveries/{deliveryId}/interviews")
    public List<InterviewResponse> listByDelivery(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("deliveryId") Integer deliveryId
    ) {
        ResumeDelivery delivery = requireDelivery(deliveryId);
        Unit unit = accessGuardService.requireUnit(delivery.getUnitId(), "企业不存在");

        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        accessGuardService.requireDeliveryAccess(style, personId, delivery, unit, "无权限查看该投递面试安排");

        Person student = personService.getById(delivery.getStudentId());
        return interviewService.list(new LambdaQueryWrapper<Interview>()
                        .eq(Interview::getDeliveryId, deliveryId)
                        .orderByDesc(Interview::getInterviewTime))
                .stream()
                .map(i -> InterviewResponse.from(i, student))
                .toList();
    }

    @GetMapping("/interviews/my")
    public List<InterviewResponse> myInterviews(@AuthenticationPrincipal PersonPrincipal principal) {
        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        accessGuardService.requireStudentRole(style, "仅学生可查看我的面试安排");

        Person student = personService.getById(personId);
        return interviewService.list(new LambdaQueryWrapper<Interview>()
                        .eq(Interview::getStudentId, personId)
                        .orderByDesc(Interview::getInterviewTime))
                .stream()
                .map(i -> InterviewResponse.from(i, student))
                .toList();
    }

    @PatchMapping("/interviews/{interviewId}/ack")
    public InterviewResponse acknowledge(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("interviewId") Integer interviewId
    ) {
        Interview interview = interviewService.getById(interviewId);
        if (interview == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "面试安排不存在");
        }

        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();
        accessGuardService.requireStudentRole(style, "仅学生可确认面试安排");
        if (!personId.equals(interview.getStudentId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅可确认自己的面试安排");
        }

        if (interview.getStatus() == null || interview.getStatus() != InterviewStatus.ACKNOWLEDGED) {
            interview.setStatus(InterviewStatus.ACKNOWLEDGED);
            interview.setStudentAckAt(LocalDateTime.now());
            interview.setUpdatedAt(LocalDateTime.now());
            interviewService.updateById(interview);

            Unit unit = accessGuardService.requireUnit(interview.getUnitId(), "企业不存在");
            if (unit.getOwnerPersonId() != null) {
                createNotification(
                        unit.getOwnerPersonId(),
                        NotificationType.INTERVIEW_ACKNOWLEDGED,
                        "学生已确认面试",
                        "学生ID=" + interview.getStudentId() + " 已确认面试安排",
                        "INTERVIEW",
                        interviewId
                );
            }
            operationAuditService.record(
                    personId,
                    style,
                    "INTERVIEW_ACKNOWLEDGED",
                    "Interview",
                    interviewId,
                    "学生确认面试安排"
            );
        }

        Person student = personService.getById(interview.getStudentId());
        return InterviewResponse.from(interview, student);
    }

    private ResumeDelivery requireDelivery(Integer deliveryId) {
        ResumeDelivery delivery = resumeDeliveryService.getById(deliveryId);
        if (delivery == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "投递记录不存在");
        }
        return delivery;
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
}
