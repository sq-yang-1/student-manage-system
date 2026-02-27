package com.student.controller;

import com.student.security.JwtService;
import com.student.security.PersonPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthController(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public record LoginRequest(
            @NotBlank(message = "用户名不能为空") String username,
            @NotBlank(message = "密码不能为空") String password
    ) {
    }

    public record LoginResponse(
            String token,
            String tokenType,
            Integer personId,
            String name,
            Integer style
    ) {
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(req.username(), req.password())
            );
            PersonPrincipal principal = (PersonPrincipal) auth.getPrincipal();
            String token = jwtService.generateToken(principal);
            return new LoginResponse(
                    token,
                    "Bearer",
                    principal.getPerson().getPersonId(),
                    principal.getPerson().getName(),
                    principal.getPerson().getStyle()
            );
        } catch (BadCredentialsException ex) {
            throw new UnauthorizedException();
        }
    }

    @GetMapping("/me")
    public LoginResponse me(@AuthenticationPrincipal PersonPrincipal principal) {
        String token = jwtService.generateToken(principal);
        return new LoginResponse(
                token,
                "Bearer",
                principal.getPerson().getPersonId(),
                principal.getPerson().getName(),
                principal.getPerson().getStyle()
        );
    }

    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public static class UnauthorizedException extends RuntimeException {
    }
}

