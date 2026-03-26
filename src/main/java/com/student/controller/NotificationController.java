package com.student.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.student.entity.Notification;
import com.student.security.PersonPrincipal;
import com.student.service.NotificationService;
import com.student.service.NotificationStreamService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationStreamService notificationStreamService;

    public NotificationController(
            NotificationService notificationService,
            NotificationStreamService notificationStreamService
    ) {
        this.notificationService = notificationService;
        this.notificationStreamService = notificationStreamService;
    }

    public record NotificationResponse(
            Integer notificationId,
            String type,
            String title,
            String content,
            Integer isRead,
            String refType,
            Integer refId,
            LocalDateTime createdAt,
            LocalDateTime readAt
    ) {
        public static NotificationResponse from(Notification n) {
            return new NotificationResponse(
                    n.getNotificationId(),
                    n.getType(),
                    n.getTitle(),
                    n.getContent(),
                    n.getIsRead(),
                    n.getRefType(),
                    n.getRefId(),
                    n.getCreatedAt(),
                    n.getReadAt()
            );
        }
    }

    public record UnreadCountResponse(Long unreadCount) {
    }

    @GetMapping
    public List<NotificationResponse> list(
            @AuthenticationPrincipal PersonPrincipal principal,
            @RequestParam(value = "unreadOnly", required = false, defaultValue = "false") boolean unreadOnly,
            @RequestParam(value = "limit", required = false, defaultValue = "50") Integer limit
    ) {
        Integer personId = principal.getPerson().getPersonId();
        int safeLimit = Math.max(1, Math.min(limit == null ? 50 : limit, 200));

        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<Notification>()
                .eq(Notification::getPersonId, personId)
                .orderByDesc(Notification::getCreatedAt)
                .last("LIMIT " + safeLimit);
        if (unreadOnly) {
            wrapper.eq(Notification::getIsRead, 0);
        }

        return notificationService.list(wrapper).stream().map(NotificationResponse::from).toList();
    }

    @GetMapping("/unread-count")
    public UnreadCountResponse unreadCount(@AuthenticationPrincipal PersonPrincipal principal) {
        Integer personId = principal.getPerson().getPersonId();
        long count = notificationService.count(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getPersonId, personId)
                .eq(Notification::getIsRead, 0));
        return new UnreadCountResponse(count);
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@AuthenticationPrincipal PersonPrincipal principal) {
        return notificationStreamService.subscribe(principal.getPerson().getPersonId());
    }

    @PatchMapping("/{notificationId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(
            @AuthenticationPrincipal PersonPrincipal principal,
            @PathVariable("notificationId") Integer notificationId
    ) {
        Integer personId = principal.getPerson().getPersonId();
        Notification n = notificationService.getById(notificationId);
        if (n == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "通知不存在");
        }
        if (!personId.equals(n.getPersonId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权限操作该通知");
        }
        if (n.getIsRead() != null && n.getIsRead() == 1) {
            return;
        }

        notificationService.update(new LambdaUpdateWrapper<Notification>()
                .set(Notification::getIsRead, 1)
                .set(Notification::getReadAt, LocalDateTime.now())
                .eq(Notification::getNotificationId, notificationId)
                .eq(Notification::getPersonId, personId));
    }

    @PatchMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead(@AuthenticationPrincipal PersonPrincipal principal) {
        Integer personId = principal.getPerson().getPersonId();
        notificationService.update(new LambdaUpdateWrapper<Notification>()
                .set(Notification::getIsRead, 1)
                .set(Notification::getReadAt, LocalDateTime.now())
                .eq(Notification::getPersonId, personId)
                .eq(Notification::getIsRead, 0));
    }
}
