package com.ikonicit.invoice.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limits how often one IP address can call the login / registration endpoints.
 * Kept in memory, so it works for a single running instance; with several instances
 * the limit belongs at the edge (web application firewall).
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private record Rule(int max, long windowMillis) {
    }

    private static final class Counter {
        long windowStart;
        int count;
    }

    private static final Map<String, Rule> RULES = Map.of(
            "/api/auth/login",               new Rule(10, 60_000L),
            "/api/auth/register",            new Rule(5, 3_600_000L),
            "/api/auth/verify-email",        new Rule(15, 600_000L),
            "/api/auth/resend-verification", new Rule(5, 3_600_000L),
            "/api/auth/forgot-password",     new Rule(5, 3_600_000L),
            "/api/auth/reset-password",      new Rule(10, 600_000L),
            "/api/auth/refresh",             new Rule(60, 60_000L));

    private final ConcurrentHashMap<String, Counter> counters = new ConcurrentHashMap<>();

    @Value("${app.ratelimit.enabled:true}")         private boolean enabled;
    @Value("${app.ratelimit.trusted-proxy-hops:1}") private int trustedProxyHops;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        return !enabled || !"POST".equals(req.getMethod()) || !RULES.containsKey(req.getServletPath());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        Rule rule = RULES.get(req.getServletPath());
        String key = req.getServletPath() + "|" + clientIp(req);
        long now = System.currentTimeMillis();

        if (counters.size() > 10_000) {
            counters.values().removeIf(old -> now - old.windowStart > 3_600_000L);
        }

        Counter c = counters.computeIfAbsent(key, k -> new Counter());
        boolean allowed;
        long retryAfter;
        synchronized (c) {
            if (now - c.windowStart >= rule.windowMillis()) {
                c.windowStart = now;
                c.count = 0;
            }
            c.count++;
            allowed = c.count <= rule.max();
            retryAfter = Math.max(1, (c.windowStart + rule.windowMillis() - now) / 1000);
        }

        if (!allowed) {
            res.setStatus(429);
            res.setHeader("Retry-After", String.valueOf(retryAfter));
            res.setContentType("application/json");
            res.getWriter().write("{\"code\":\"RATE_LIMITED\",\"message\":\"Too many requests. Please try again later.\"}");
            return;
        }
        chain.doFilter(req, res);
    }

    /** Behind Azure the real client is the entry added by the platform: the last one, not the first. */
    private String clientIp(HttpServletRequest req) {
        String xff = req.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            String[] parts = xff.split(",");
            String ip = parts[Math.max(0, parts.length - trustedProxyHops)].trim();
            int colon = ip.lastIndexOf(':');
            if (colon > -1 && ip.indexOf(':') == colon) {
                ip = ip.substring(0, colon);          // strip ":port" from IPv4
            }
            return ip;
        }
        return req.getRemoteAddr();
    }
}