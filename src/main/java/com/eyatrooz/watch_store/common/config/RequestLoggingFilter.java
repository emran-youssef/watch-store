package com.eyatrooz.watch_store.common.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

// One line per finished request in the console, dev only. Bodies are left out on purpose: they carry passwords.
@Slf4j
@Component
@Profile("dev")
public class RequestLoggingFilter extends OncePerRequestFilter {

    // Skip the browser's CORS preflight calls
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request){
        return "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long start = System.currentTimeMillis();
        try {
            chain.doFilter(request, response);
        } finally {
            log.info("Request [{} {}] {} in {} ms",
                    request.getMethod(), pathWithQuery(request), response.getStatus(), System.currentTimeMillis() - start);
        }
    }

    private static String pathWithQuery(HttpServletRequest request){
        String query = request.getQueryString();
        if (query == null)
            return request.getRequestURI();

        return request.getRequestURI() + "?" + query;
    }
}
