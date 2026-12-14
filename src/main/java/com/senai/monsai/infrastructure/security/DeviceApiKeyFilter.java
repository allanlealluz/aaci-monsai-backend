package com.senai.monsai.infrastructure.security;

import com.senai.monsai.infrastructure.config.properties.DeviceProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Autentica dispositivos IoT no endpoint de ingestão de telemetria via HTTP.
 * O device deve enviar o header {@code X-Device-Api-Key}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceApiKeyFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Device-Api-Key";

    private final DeviceProperties deviceProperties;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !("POST".equalsIgnoreCase(request.getMethod())
                && "/api/telemetria".equals(request.getServletPath()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String provided = request.getHeader(HEADER);
        String expected = deviceProperties.apiKey();

        if (expected == null || expected.isBlank() || !constantTimeEquals(provided, expected)) {
            log.warn("Tentativa de ingestão de telemetria sem API key válida. ip={}", request.getRemoteAddr());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "DeviceApiKey");
            response.getWriter().write("""
                    {"type":"about:blank","title":"Unauthorized","status":401,
                     "detail":"Header X-Device-Api-Key ausente ou inválido."}
                    """);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean constantTimeEquals(String provided, String expected) {
        if (provided == null) {
            return false;
        }
        return MessageDigest.isEqual(
                provided.getBytes(StandardCharsets.UTF_8),
                expected.getBytes(StandardCharsets.UTF_8)
        );
    }
}
