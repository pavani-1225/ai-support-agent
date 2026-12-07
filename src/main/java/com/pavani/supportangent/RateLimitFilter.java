package com.pavani.supportangent;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final int PER_IP_PER_HOUR = 20;
    private static final int GLOBAL_PER_DAY = 120;
    private static final long HOUR_MS = 3_600_000L;

    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();
    private final AtomicInteger dayCount = new AtomicInteger();
    private volatile LocalDate day = LocalDate.now();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"/agent".equals(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        rollDay();
        if (!allowIp(request.getRemoteAddr())) {
            deny(response, "Too many requests from your address. Please try again later.");
            return;
        }
        if (dayCount.incrementAndGet() > GLOBAL_PER_DAY) {
            deny(response, "The demo has reached its daily limit. Please try again tomorrow.");
            return;
        }
        chain.doFilter(request, response);
    }

    private synchronized void rollDay() {
        LocalDate today = LocalDate.now();
        if (!today.equals(day)) {
            day = today;
            dayCount.set(0);
        }
    }

    private boolean allowIp(String ip) {
        long now = System.currentTimeMillis();
        Deque<Long> times = hits.computeIfAbsent(ip, k -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && now - times.peekFirst() > HOUR_MS) {
                times.pollFirst();
            }
            if (times.size() >= PER_IP_PER_HOUR) {
                return false;
            }
            times.addLast(now);
            return true;
        }
    }

    private void deny(HttpServletResponse response, String message) throws IOException {
        response.setStatus(429);
        response.setContentType("text/plain;charset=UTF-8");
        response.getWriter().write(message);
    }
}