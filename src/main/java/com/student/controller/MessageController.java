package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.student.entity.Person;
import com.student.entity.PersonStyle;
import com.student.entity.StudentUnitMessage;
import com.student.entity.Unit;
import com.student.security.PersonPrincipal;
import com.student.service.PersonService;
import com.student.service.StudentUnitMessageService;
import com.student.service.UnitService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class MessageController {

    private final StudentUnitMessageService messageService;
    private final UnitService unitService;
    private final PersonService personService;

    public MessageController(StudentUnitMessageService messageService, UnitService unitService, PersonService personService) {
        this.messageService = messageService;
        this.unitService = unitService;
        this.personService = personService;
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

    public record ConversationResponse(
            Integer studentId,
            String studentName,
            String lastMessage,
            Integer lastFromRole,
            LocalDateTime lastCreatedAt,
            Long unreadCount
    ) {
    }

    public record CreateMessageRequest(
            @NotBlank(message = "内容不能为空") String content,
            Integer studentId
    ) {
    }

    @GetMapping("/units/{unitId}/messages")
    public List<MessageResponse> listByUnit(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("unitId") Integer unitId,
            @org.springframework.web.bind.annotation.RequestParam(value = "studentId", required = false) Integer studentId
    ) {
        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();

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

        // 企业账号可以按 studentId 查看指定学生会话，不传则返回全部
        if (isCompanyOwner) {
            if (studentId != null) {
                wrapper.eq(StudentUnitMessage::getStudentId, studentId);
            }
        } else {
            // 非企业所属账号（学生）只能看自己的会话
            wrapper.eq(StudentUnitMessage::getStudentId, personId);
        }

        List<StudentUnitMessage> messages = messageService.list(wrapper);

        // 企业打开某学生会话时，将该学生发给企业的消息置为已读
        if (isCompanyOwner && studentId != null) {
            messageService.update(new LambdaUpdateWrapper<StudentUnitMessage>()
                    .set(StudentUnitMessage::getIsRead, 1)
                    .eq(StudentUnitMessage::getUnitId, unitId)
                    .eq(StudentUnitMessage::getStudentId, studentId)
                    .eq(StudentUnitMessage::getFromRole, 1)
                    .eq(StudentUnitMessage::getIsRead, 0));
        }

        return messages.stream()
                .map(MessageResponse::from)
                .toList();
    }

    @GetMapping("/units/{unitId}/conversations")
    public List<ConversationResponse> listConversations(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("unitId") Integer unitId
    ) {
        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();

        Unit unit = unitService.getById(unitId);
        if (unit == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "单位不存在");
        }

        boolean isAdmin = style != null && style == PersonStyle.ADMIN;
        boolean isCompanyOwner = unit.getOwnerPersonId() != null
                && unit.getOwnerPersonId().equals(personId);
        if (!isAdmin && !isCompanyOwner) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅管理员或单位所属企业可查看会话");
        }

        List<StudentUnitMessage> list = messageService.list(new LambdaQueryWrapper<StudentUnitMessage>()
                .eq(StudentUnitMessage::getUnitId, unitId)
                .orderByDesc(StudentUnitMessage::getCreatedAt));

        Map<Integer, StudentUnitMessage> lastByStudent = new HashMap<>();
        Map<Integer, Long> unreadByStudent = new HashMap<>();
        for (StudentUnitMessage m : list) {
            Integer sid = m.getStudentId();
            if (sid == null) continue;
            if (!lastByStudent.containsKey(sid)) {
                lastByStudent.put(sid, m);
            }
            boolean unreadToCompany = m.getFromRole() != null
                    && m.getFromRole() == 1
                    && m.getIsRead() != null
                    && m.getIsRead() == 0;
            if (unreadToCompany) {
                unreadByStudent.put(sid, unreadByStudent.getOrDefault(sid, 0L) + 1L);
            }
        }

        List<ConversationResponse> res = new ArrayList<>();
        for (Map.Entry<Integer, StudentUnitMessage> entry : lastByStudent.entrySet()) {
            Integer sid = entry.getKey();
            StudentUnitMessage last = entry.getValue();
            Person student = personService.getById(sid);
            String studentName = student == null ? null : student.getName();
            res.add(new ConversationResponse(
                    sid,
                    studentName,
                    last.getContent(),
                    last.getFromRole(),
                    last.getCreatedAt(),
                    unreadByStudent.getOrDefault(sid, 0L)
            ));
        }
        res.sort((a, b) -> {
            LocalDateTime ta = a.lastCreatedAt();
            LocalDateTime tb = b.lastCreatedAt();
            if (ta == null && tb == null) return 0;
            if (ta == null) return 1;
            if (tb == null) return -1;
            return tb.compareTo(ta);
        });
        return res;
    }

    @PostMapping("/units/{unitId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse create(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("unitId") Integer unitId,
            @Valid @RequestBody CreateMessageRequest req
    ) {
        Integer personId = principal.getPerson().getPersonId();
        Unit unit = unitService.getById(unitId);
        if (unit == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "单位不存在");
        }

        Integer style = principal.getPerson().getStyle();
        boolean isCompany = style != null && style == PersonStyle.COMPANY;
        Integer targetStudentId;
        if (isCompany) {
            boolean isCompanyOwner = unit.getOwnerPersonId() != null && unit.getOwnerPersonId().equals(personId);
            if (!isCompanyOwner) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "企业账号只能向所属单位发送消息");
            }
            if (req.studentId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "企业发送消息时必须指定 studentId");
            }
            Person student = personService.getById(req.studentId());
            if (student == null || student.getStyle() == null || student.getStyle() != PersonStyle.STUDENT) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "studentId 无效");
            }
            targetStudentId = req.studentId();
        } else {
            // 学生账号只能使用自己的学生ID
            targetStudentId = personId;
        }

        Integer fromRole = principal.getPerson().getStyle() != null
                && principal.getPerson().getStyle() == PersonStyle.COMPANY ? 2 : 1;

        StudentUnitMessage m = new StudentUnitMessage();
        m.setStudentId(targetStudentId);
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
