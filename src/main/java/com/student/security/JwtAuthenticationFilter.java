package com.student.security;

import com.student.entity.Person;
import com.student.service.PersonService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final PersonService personService;
    private final PersonPrincipalFactory principalFactory;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            PersonService personService,
            PersonPrincipalFactory principalFactory
    ) {
        this.jwtService = jwtService;
        this.personService = personService;
        this.principalFactory = principalFactory;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String token = resolveToken(request);
        if (token == null) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            Claims claims = jwtService.parseClaims(token);
            Integer personId = claims.get("personId", Integer.class);
            Integer style = claims.get("style", Integer.class);

            if (personId != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                Person person = personService.getById(personId);
                if (person != null) {
                    PersonPrincipal principal = principalFactory.create(person, style);
                    UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                            principal, null, principal.getAuthorities()
                    );
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            }
        } catch (Exception ignored) {
            // token 非法/过期：不设置认证信息，交由后续鉴权返回 401
        }

        filterChain.doFilter(request, response);
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring("Bearer ".length()).trim();
        }
        String queryToken = request.getParameter("access_token");
        if (queryToken != null && !queryToken.isBlank()) {
            return queryToken.trim();
        }
        return null;
    }
}
