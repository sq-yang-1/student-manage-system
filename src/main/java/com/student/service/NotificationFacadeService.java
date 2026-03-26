package com.student.service;

import com.student.entity.Notification;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class NotificationFacadeService {

    private final NotificationService notificationService;
    private final NotificationStreamService notificationStreamService;

    public NotificationFacadeService(
            NotificationService notificationService,
            NotificationStreamService notificationStreamService
    ) {
        this.notificationService = notificationService;
        this.notificationStreamService = notificationStreamService;
    }

    public Notification saveNotification(Notification notification) {
        if (notification.getCreatedAt() == null) {
            notification.setCreatedAt(LocalDateTime.now());
        }
        if (notification.getIsRead() == null) {
            notification.setIsRead(0);
        }
        notificationService.save(notification);
        notificationStreamService.publish(notification);
        return notification;
    }
}
