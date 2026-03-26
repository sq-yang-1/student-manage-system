package com.student.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CaptchaService {

    private static final String ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final int CODE_LENGTH = 5;
    private static final Duration EXPIRE_AFTER = Duration.ofMinutes(5);

    private final SecureRandom random = new SecureRandom();
    private final Map<String, CaptchaEntry> store = new ConcurrentHashMap<>();

    public record CaptchaChallenge(String captchaId, String imageData, Integer expiresInSeconds) {
    }

    public CaptchaChallenge generateChallenge() {
        clearExpired();

        String captchaId = UUID.randomUUID().toString();
        String code = randomCode();
        Instant expireAt = Instant.now().plus(EXPIRE_AFTER);
        store.put(captchaId, new CaptchaEntry(code, expireAt));

        String svg = buildSvg(code);
        String imageData = "data:image/svg+xml;base64," + Base64.getEncoder()
                .encodeToString(svg.getBytes(StandardCharsets.UTF_8));
        return new CaptchaChallenge(captchaId, imageData, (int) EXPIRE_AFTER.toSeconds());
    }

    public void verifyOrThrow(String captchaId, String captchaCode) {
        clearExpired();

        if (captchaId == null || captchaId.isBlank() || captchaCode == null || captchaCode.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "验证码不能为空");
        }

        CaptchaEntry entry = store.remove(captchaId);
        if (entry == null || entry.expireAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "验证码已失效，请刷新后重试");
        }

        if (!entry.code().equalsIgnoreCase(captchaCode.trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "验证码错误");
        }
    }

    private void clearExpired() {
        Instant now = Instant.now();
        store.entrySet().removeIf(entry -> entry.getValue().expireAt().isBefore(now));
    }

    private String randomCode() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }

    private String buildSvg(String code) {
        StringBuilder noise = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            int x1 = random.nextInt(160);
            int y1 = random.nextInt(52);
            int x2 = random.nextInt(160);
            int y2 = random.nextInt(52);
            String color = i % 2 == 0 ? "#9db8ff" : "#c7d8ff";
            noise.append("<line x1=\"").append(x1)
                    .append("\" y1=\"").append(y1)
                    .append("\" x2=\"").append(x2)
                    .append("\" y2=\"").append(y2)
                    .append("\" stroke=\"").append(color)
                    .append("\" stroke-width=\"1.2\"/>");
        }

        StringBuilder text = new StringBuilder();
        for (int i = 0; i < code.length(); i++) {
            int x = 18 + i * 26;
            int y = 34 + random.nextInt(10) - 5;
            int rotate = random.nextInt(30) - 15;
            String fill = i % 2 == 0 ? "#1d4ed8" : "#0f172a";
            text.append("<text x=\"").append(x)
                    .append("\" y=\"").append(y)
                    .append("\" font-size=\"24\" font-family=\"Arial, sans-serif\" font-weight=\"700\" fill=\"")
                    .append(fill)
                    .append("\" transform=\"rotate(").append(rotate).append(' ').append(x).append(' ').append(y).append(")\">")
                    .append(code.charAt(i))
                    .append("</text>");
        }

        return """
                <svg xmlns="http://www.w3.org/2000/svg" width="160" height="52" viewBox="0 0 160 52">
                  <defs>
                    <linearGradient id="bg" x1="0%%" x2="100%%" y1="0%%" y2="100%%">
                      <stop offset="0%%" stop-color="#f8fbff"/>
                      <stop offset="100%%" stop-color="#e1ecff"/>
                    </linearGradient>
                  </defs>
                  <rect x="1" y="1" width="158" height="50" rx="12" fill="url(#bg)" stroke="#aac2ff" stroke-width="1.5"/>
                  %s
                  %s
                </svg>
                """.formatted(noise, text);
    }

    private record CaptchaEntry(String code, Instant expireAt) {
    }
}
