package com.parking.identity.infrastructure.security;

import com.parking.identity.domain.model.UserId;
import com.parking.identity.domain.repository.AdminUserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIX = "Bearer ";

    private final JwtService jwt;
    private final AdminUserRepository users;

    public JwtAuthenticationFilter(JwtService jwt, AdminUserRepository users) {
        this.jwt = jwt;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(PREFIX)
            && SecurityContextHolder.getContext().getAuthentication() == null) {

            jwt.parse(header.substring(PREFIX.length()).trim())
                .flatMap(c -> users.findById(new UserId(c.userId()))
                    .filter(u -> u.tokenVersion() == c.tokenVersion()))
                .ifPresent(user -> {
                    var auth = new UsernamePasswordAuthenticationToken(
                        new AuthenticatedUser(user.id().value(), user.username().value()),
                        null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
                    auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContext context = SecurityContextHolder.createEmptyContext();
                    context.setAuthentication(auth);
                    SecurityContextHolder.setContext(context);
                });
        }
        chain.doFilter(request, response);
    }
}
