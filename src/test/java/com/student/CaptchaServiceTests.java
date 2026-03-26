package com.student;

import com.student.service.CaptchaService;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class CaptchaServiceTests {

    @Test
    void generateChallenge_returns_svg_data_uri() {
        CaptchaService service = new CaptchaService();

        CaptchaService.CaptchaChallenge challenge = service.generateChallenge();

        assertNotNull(challenge);
        assertNotNull(challenge.captchaId());
        assertFalse(challenge.captchaId().isBlank());
        assertNotNull(challenge.imageData());
        assertTrue(challenge.imageData().startsWith("data:image/svg+xml;base64,"));
        assertEquals(300, challenge.expiresInSeconds());

        String encoded = challenge.imageData().substring("data:image/svg+xml;base64,".length());
        String svg = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
        assertTrue(svg.contains("<svg"));
        assertTrue(svg.contains("</svg>"));
    }
}
