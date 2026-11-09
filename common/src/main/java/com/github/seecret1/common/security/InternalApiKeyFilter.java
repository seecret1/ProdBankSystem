package com.github.seecret1.common.security;

import com.github.seecret1.common.config.InternalApiKeyProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RequiredArgsConstructor
public class InternalApiKeyFilter extends OncePerRequestFilter {

    private final InternalApiKeyProperties properties;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String actualApiKey = request.getHeader(properties.headerName());

        boolean valid = actualApiKey != null
                && MessageDigest.isEqual(
                    properties.apiKey().getBytes(StandardCharsets.UTF_8),
                    actualApiKey.getBytes(StandardCharsets.UTF_8)
                );

        if (!valid) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid internal API key");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
