package com.student.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Profile("dev")
@RestController
@RequestMapping("/api/v1/dev/bcrypt")
public class DevBcryptController {

    private final PasswordEncoder passwordEncoder;

    public DevBcryptController(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    public record HashRequest(@NotBlank(message = "password不能为空") String password) {
    }

    public record HashResponse(String hash) {
    }

    public record VerifyRequest(
            @NotBlank(message = "password不能为空") String password,
            @NotBlank(message = "hash不能为空") String hash
    ) {
    }

    public record VerifyResponse(boolean matches) {
    }

    @PostMapping("/hash")
    public HashResponse hash(@Valid @RequestBody HashRequest req, HttpServletRequest request) {
        guardLocalhost(request);
        return new HashResponse(passwordEncoder.encode(req.password()));
    }

    @PostMapping("/verify")
    public VerifyResponse verify(@Valid @RequestBody VerifyRequest req, HttpServletRequest request) {
        guardLocalhost(request);
        return new VerifyResponse(passwordEncoder.matches(req.password(), req.hash()));
    }

    private static void guardLocalhost(HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        if (!"127.0.0.1".equals(ip) && !"0:0:0:0:0:0:0:1".equals(ip) && !"::1".equals(ip)) {
            throw new ForbiddenException();
        }
    }

    @ResponseStatus(HttpStatus.FORBIDDEN)
    public static class ForbiddenException extends RuntimeException {
    }
}

