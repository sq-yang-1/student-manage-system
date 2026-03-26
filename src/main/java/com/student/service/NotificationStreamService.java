package com.student.service;

import com.student.entity.Notification;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class NotificationStreamService {

    private final Map<Integer, Map<Long, SseEmitter>> emittersByPerson = new ConcurrentHashMap<>();

    public SseEmitter subscribe(Integer personId) {
        SseEmitter emitter = new SseEmitter(0L);
        long emitterId = System.nanoTime();
        emittersByPerson.computeIfAbsent(personId, key -> new ConcurrentHashMap<>()).put(emitterId, emitter);

        emitter.onCompletion(() -> remove(personId, emitterId));
        emitter.onTimeout(() -> remove(personId, emitterId));
        emitter.onError(ex -> remove(personId, emitterId));

        try {
            emitter.send(SseEmitter.event().name("connected").data(Map.of("personId", personId)));
        } catch (IOException ex) {
            remove(personId, emitterId);
        }
        return emitter;
    }

    public void publish(Notification notification) {
        if (notification == null || notification.getPersonId() == null) {
            return;
        }
        Map<Long, SseEmitter> emitters = emittersByPerson.get(notification.getPersonId());
        if (emitters == null || emitters.isEmpty()) {
            return;
        }
        for (Map.Entry<Long, SseEmitter> entry : emitters.entrySet()) {
            try {
                entry.getValue().send(SseEmitter.event().name("notification").data(Map.of(
                        "notificationId", notification.getNotificationId(),
                        "type", notification.getType(),
                        "title", notification.getTitle(),
                        "refId", notification.getRefId()
                )));
            } catch (IOException ex) {
                remove(notification.getPersonId(), entry.getKey());
            }
        }
    }

    public void publishLightweight(Integer personId, String eventName, Map<String, Object> payload) {
        if (personId == null) {
            return;
        }
        Map<Long, SseEmitter> emitters = emittersByPerson.get(personId);
        if (emitters == null || emitters.isEmpty()) {
            return;
        }
        for (Map.Entry<Long, SseEmitter> entry : emitters.entrySet()) {
            try {
                entry.getValue().send(SseEmitter.event().name(eventName).data(payload));
            } catch (IOException ex) {
                remove(personId, entry.getKey());
            }
        }
    }

    private void remove(Integer personId, Long emitterId) {
        Map<Long, SseEmitter> emitters = emittersByPerson.get(personId);
        if (emitters == null) {
            return;
        }
        emitters.remove(emitterId);
        if (emitters.isEmpty()) {
            emittersByPerson.remove(personId);
        }
    }
}
