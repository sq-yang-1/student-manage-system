package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.student.entity.Person;
import com.student.entity.PersonStyle;
import com.student.entity.StudentUnitMessage;
import com.student.entity.Unit;
import com.student.security.PersonPrincipal;
import com.student.service.AccessGuardService;
import com.student.service.PersonService;
import com.student.service.StudentUnitMessageService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
public class MessageController {

    private final StudentUnitMessageService messageService;
    private final PersonService personService;
    private final AccessGuardService accessGuardService;

    public MessageController(
            StudentUnitMessageService messageService,
            PersonService personService,
            AccessGuardService accessGuardService
    ) {
        this.messageService = messageService;
        this.personService = personService;
        this.accessGuardService = accessGuardService;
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

    public record BatchReadRequest(List<Integer> studentIds) {
    }

    @GetMapping("/units/{unitId}/messages")
    public List<MessageResponse> listByUnit(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("unitId") Integer unitId,
            @org.springframework.web.bind.annotation.RequestParam(value = "studentId", required = false) Integer studentId,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "size", required = false, defaultValue = "200") Integer size,
            HttpServletResponse response
    ) {
        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();

        Unit unit = accessGuardService.requireUnit(unitId, "单位不存在");

        // 判断当前是否为该单位所属企业账号：基于 Unit.OwnerPersonID 精确关联
        boolean isAdmin = style != null && style == PersonStyle.ADMIN;
        boolean isCompanyOwner = unit.getOwnerPersonId() != null
                && unit.getOwnerPersonId().equals(personId);

        LambdaQueryWrapper<StudentUnitMessage> wrapper = new LambdaQueryWrapper<StudentUnitMessage>()
                .eq(StudentUnitMessage::getUnitId, unitId)
                .orderByDesc(StudentUnitMessage::getCreatedAt);

        // 企业账号可以按 studentId 查看指定学生会话，不传则返回全部
        if (isCompanyOwner || isAdmin) {
            if (studentId != null) {
                wrapper.eq(StudentUnitMessage::getStudentId, studentId);
            }
        } else {
            // 非企业所属账号（学生）只能看自己的会话
            accessGuardService.requireStudentRole(style, "仅学生或企业/管理员可查看会话");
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

        List<StudentUnitMessage> paged = paginate(messages, page, size);
        writePageHeaders(response, messages.size(), page, size);

        return paged.stream()
                .map(MessageResponse::from)
                .toList();
    }

    @GetMapping("/units/{unitId}/conversations")
    public List<ConversationResponse> listConversations(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("unitId") Integer unitId,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "unreadOnly", required = false, defaultValue = "false") boolean unreadOnly,
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "size", required = false, defaultValue = "20") Integer size,
            HttpServletResponse response
    ) {
        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();

        Unit unit = accessGuardService.requireUnit(unitId, "单位不存在");
        accessGuardService.requireAdminOrUnitOwner(style, personId, unit, "仅管理员或单位所属企业可查看会话");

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
            String studentName = student == null ? null : student.getUsername();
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
        String kw = keyword == null ? "" : keyword.trim().toLowerCase();
        List<ConversationResponse> filtered = res.stream()
                .filter(c -> {
                    if (!unreadOnly) {
                        return true;
                    }
                    return c.unreadCount() != null && c.unreadCount() > 0;
                })
                .filter(c -> {
                    if (!StringUtils.hasText(kw)) {
                        return true;
                    }
                    String sid = String.valueOf(c.studentId() == null ? "" : c.studentId());
                    String name = c.studentName() == null ? "" : c.studentName().toLowerCase();
                    String last = c.lastMessage() == null ? "" : c.lastMessage().toLowerCase();
                    return sid.contains(kw) || name.contains(kw) || last.contains(kw);
                })
                .toList();
        List<ConversationResponse> paged = paginate(filtered, page, size);
        writePageHeaders(response, filtered.size(), page, size);
        return paged;
    }

    @PatchMapping("/units/{unitId}/conversations/read-batch")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void batchMarkRead(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("unitId") Integer unitId,
            @RequestBody(required = false) BatchReadRequest req
    ) {
        Integer personId = principal.getPerson().getPersonId();
        Integer style = principal.getPerson().getStyle();

        Unit unit = accessGuardService.requireUnit(unitId, "单位不存在");
        accessGuardService.requireAdminOrUnitOwner(style, personId, unit, "仅管理员或单位所属企业可批量已读");

        LambdaUpdateWrapper<StudentUnitMessage> wrapper = new LambdaUpdateWrapper<StudentUnitMessage>()
                .set(StudentUnitMessage::getIsRead, 1)
                .eq(StudentUnitMessage::getUnitId, unitId)
                .eq(StudentUnitMessage::getFromRole, 1)
                .eq(StudentUnitMessage::getIsRead, 0);

        if (req != null && req.studentIds() != null && !req.studentIds().isEmpty()) {
            Set<Integer> ids = req.studentIds().stream()
                    .filter(id -> id != null && id > 0)
                    .collect(Collectors.toSet());
            if (!ids.isEmpty()) {
                wrapper.in(StudentUnitMessage::getStudentId, ids);
            }
        }
        messageService.update(wrapper);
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

    @PostMapping("/units/{unitId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse create(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("unitId") Integer unitId,
            @Valid @RequestBody CreateMessageRequest req
    ) {
        Integer personId = principal.getPerson().getPersonId();
        Unit unit = accessGuardService.requireUnit(unitId, "单位不存在");

        Integer style = principal.getPerson().getStyle();
        boolean isCompany = style != null && style == PersonStyle.COMPANY;
        Integer targetStudentId;
        if (isCompany) {
            accessGuardService.requireUnitOwner(style, personId, unit, "企业账号只能向所属单位发送消息");
            if (req.studentId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "企业发送消息时必须指定 studentId");
            }
            accessGuardService.requireStudentPerson(req.studentId(), "studentId 无效");
            targetStudentId = req.studentId();
        } else {
            // 学生账号只能使用自己的学生ID
            accessGuardService.requireStudentRole(style, "仅学生或企业可发送消息");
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
