package com.Finverse.RateLimit;

import com.Finverse.User.Entity.User;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class RateLimitFilter extends OncePerRequestFilter {


    private final RateLimitService rateLimitService;


    public RateLimitFilter(RateLimitService rateLimitService) {
        this.rateLimitService = rateLimitService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {


        String path = request.getRequestURI();

        if (!path.startsWith("/api/")) {
            filterChain.doFilter(request, response);
            return;
        }

        String key;
        int limit;

        if (path.startsWith("/api/v1/auth/")) {

            key = "rate:auth:" + request.getRemoteAddr();
            limit = 10;

        } else {

            Authentication authentication =
                    SecurityContextHolder.getContext().getAuthentication();

            if (authentication == null ||
                    !(authentication.getPrincipal() instanceof User)) {

                filterChain.doFilter(request, response);
                return;
            }


            User user = (User) authentication.getPrincipal();

            key = "rate:user:" + user.getId();
            limit = 60;
        }

        System.out.println("Rate Limit Key: " + key);
        boolean allowed = rateLimitService.isAllowed(key, limit);

        if (!allowed) {

            response.setStatus(429);
            response.setContentType("application/json");

            response.getWriter().write(
                    "{\"message\":\"Too many requests. Please try again later.\"}"
            );

            return;
        }

        filterChain.doFilter(request, response);

    }
}
