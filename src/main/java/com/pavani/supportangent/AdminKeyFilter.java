package com.pavani.supportangent;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;

@Component
public class AdminKeyFilter extends OncePerRequestFilter {

    // Everything NOT in this list needs the admin key (deny by default).
    private static final Set<String> PUBLIC_PATHS =
            Set.of("/", "/index.html", "/agent", "/favicon.ico", "/error");

    private final String adminKey = System.getenv("ADMIN_KEY");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return PUBLIC_PATHS.contains(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if (adminKey == null || adminKey.isBlank()) {
            reject(response, 403, "Admin endpoints are disabled: no ADMIN_KEY is configured.");
            return;
        }
        String given = request.getHeader("X-Admin-Key");
        if (given == null) {
            given = request.getParameter("key");
        }
        boolean ok = given != null && MessageDigest.isEqual(
                given.getBytes(StandardCharsets.UTF_8), adminKey.getBytes(StandardCharsets.UTF_8));
        if (!ok) {
            reject(response, 401, "Unauthorized.");
            return;
        }
        chain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("text/plain;charset=UTF-8");
        response.getWriter().write(message);
    }
}
