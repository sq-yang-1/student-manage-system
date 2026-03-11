package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.student.entity.PersonStyle;
import com.student.entity.StudentUnitMessage;
import com.student.entity.Unit;
import com.student.security.PersonPrincipal;
import com.student.service.StudentUnitMessageService;
import com.student.service.UnitService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class MessageController {

    private final StudentUnitMessageService messageService;
    private final UnitService unitService;

    public MessageController(StudentUnitMessageService messageService, UnitService unitService) {
        this.messageService = messageService;
        this.unitService = unitService;
    }

    public record MessageResponse(
            Integer messageId,
            Integer studentId,
            Integer unitId,
            Integer fromRole,
            String content,
            Integer isRead,
            LocalDateTime createdAt
    ) {
        public static MessageResponse from(StudentUnitMessage m) {
            return new MessageResponse(
                    m.getMessageId(),
                    m.getStudentId(),
                    m.getUnitId(),
                    m.getFromRole(),
                    m.getContent(),
                    m.getIsRead(),
                    m.getCreatedAt()
            );
        }
    }

    public record CreateMessageRequest(
            @NotBlank(message = "内容不能为空") String content
    ) {
    }

    @GetMapping("/units/{unitId}/messages")
    public List<MessageResponse> listByUnit(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("unitId") Integer unitId
    ) {
        Integer personId = principal.getPerson().getPersonId();

        Unit unit = unitService.getById(unitId);
        if (unit == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "单位不存在");
        }

        // 判断当前是否为该单位所属企业账号：基于 Unit.OwnerPersonID 精确关联
        boolean isCompanyOwner = unit.getOwnerPersonId() != null
                && unit.getOwnerPersonId().equals(personId);

        LambdaQueryWrapper<StudentUnitMessage> wrapper = new LambdaQueryWrapper<StudentUnitMessage>()
                .eq(StudentUnitMessage::getUnitId, unitId)
                .orderByDesc(StudentUnitMessage::getCreatedAt);

        // 如果不是企业账号，则视为学生，只看当前学生自己的留言
        if (!isCompanyOwner) {
            wrapper.eq(StudentUnitMessage::getStudentId, personId);
        }

        return messageService.list(wrapper).stream()
                .map(MessageResponse::from)
                .toList();
    }

    @PostMapping("/units/{unitId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse create(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("unitId") Integer unitId,
            @Valid @RequestBody CreateMessageRequest req
    ) {
        Integer studentId = principal.getPerson().getPersonId();
        Unit unit = unitService.getById(unitId);
        if (unit == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "单位不存在");
        }

        Integer style = principal.getPerson().getStyle();
        boolean isCompany = style != null && style == PersonStyle.COMPANY;
        if (isCompany) {
            boolean isCompanyOwner = unit.getOwnerPersonId() != null && unit.getOwnerPersonId().equals(studentId);
            if (!isCompanyOwner) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "企业账号只能向所属单位发送消息");
            }
        }

        Integer fromRole = principal.getPerson().getStyle() != null
                && principal.getPerson().getStyle() == PersonStyle.COMPANY ? 2 : 1;

        StudentUnitMessage m = new StudentUnitMessage();
        m.setStudentId(studentId);
        m.setUnitId(unitId);
        m.setFromRole(fromRole);
        m.setContent(req.content());
        m.setIsRead(0);
        m.setCreatedAt(LocalDateTime.now());
        m.setUpdatedAt(LocalDateTime.now());
        messageService.save(m);
        return MessageResponse.from(m);
    }
}
