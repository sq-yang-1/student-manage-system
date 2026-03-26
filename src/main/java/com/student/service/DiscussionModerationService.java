package com.student.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DiscussionModerationService {

    private static final List<String> BLOCKED_TERMS = List.of(
            "赌博",
            "色情",
            "诈骗",
            "暴力",
            "恐怖"
    );

    public void verifyText(String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        String normalized = text.toLowerCase();
        for (String term : BLOCKED_TERMS) {
            if (normalized.contains(term)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "内容包含不合规词语，请调整后重试");
            }
        }
        if (normalized.contains("http://") || normalized.contains("https://")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "讨论区暂不支持外链，请删除链接后重试");
        }
    }
}
