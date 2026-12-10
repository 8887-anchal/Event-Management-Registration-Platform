package com.eventsphere.gateway.filter;

import com.eventsphere.common.dto.ApiError;
import com.eventsphere.common.security.AuthenticatedPrincipal;
import com.eventsphere.common.security.JwtTokenService;
import com.eventsphere.gateway.service.TokenRevocationCache;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * Global gateway security filter: enforces JWT authentication on protected routes,
 * strips spoofed internal headers, checks Kafka-synced token revocation, and attaches security headers.
 */
@Component
public class JwtGatewayFilter implements GlobalFilter, Ordered {

    private static final List<String> PUBLIC_PATH_PREFIXES = List.of(
            "/api/auth/login",
            "/api/auth/signup",
            "/api/auth/admin/login",
            "/api/public/",
            "/api/tickets/",
            "/actuator/health"
    );

    private final JwtTokenService jwtTokenService;
    private final TokenRevocationCache revocationCache;
    private final ObjectMapper objectMapper;

    public JwtGatewayFilter(
            JwtTokenService jwtTokenService,
            TokenRevocationCache revocationCache,
            ObjectMapper objectMapper
    ) {
        this.jwtTokenService = jwtTokenService;
        this.revocationCache = revocationCache;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        HttpMethod method = request.getMethod();

        String correlationId = request.getHeaders().getFirst("X-Correlation-Id");
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        // Security response headers on every response
        ServerHttpResponse response = exchange.getResponse();
        response.getHeaders().set("X-Correlation-Id", correlationId);
        response.getHeaders().set("X-Content-Type-Options", "nosniff");
        response.getHeaders().set("X-Frame-Options", "DENY");
        response.getHeaders().set("Referrer-Policy", "strict-origin-when-cross-origin");

        // Always strip client-supplied internal identity headers to prevent spoofing
        ServerHttpRequest.Builder sanitizedBuilder = request.mutate()
                .headers(headers -> {
                    headers.remove("X-Auth-Account-Id");
                    headers.remove("X-Auth-Org-Id");
                    headers.remove("X-Auth-Role");
                    headers.remove("X-Internal-Secret");
                })
                .header("X-Correlation-Id", correlationId);

        if (HttpMethod.OPTIONS.equals(method) || isPublicEndpoint(path, method)) {
            return chain.filter(exchange.mutate().request(sanitizedBuilder.build()).build());
        }

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return writeError(exchange, HttpStatus.UNAUTHORIZED, "Authentication required", path);
        }

        String token = authHeader.substring(7).trim();
        AuthenticatedPrincipal principal;
        try {
            principal = jwtTokenService.parseAndValidate(token);
        } catch (Exception ex) {
            return writeError(exchange, HttpStatus.UNAUTHORIZED, "Invalid or expired authentication token", path);
        }

        if (revocationCache.isRevoked(principal.jti())) {
            return writeError(exchange, HttpStatus.UNAUTHORIZED, "Session has been logged out", path);
        }

        if (revocationCache.isOrganizationInactive(principal.orgId())) {
            return writeError(exchange, HttpStatus.FORBIDDEN, "Your organization account has been deactivated", path);
        }

        if (path.startsWith("/api/admin/") && !principal.isPlatformAdmin()) {
            return writeError(exchange, HttpStatus.FORBIDDEN, "Platform administrator privileges required", path);
        }

        sanitizedBuilder
                .header("X-Auth-Account-Id", String.valueOf(principal.accountId()))
                .header("X-Auth-Role", principal.role().name());
        if (principal.orgId() != null) {
            sanitizedBuilder.header("X-Auth-Org-Id", String.valueOf(principal.orgId()));
        }

        return chain.filter(exchange.mutate().request(sanitizedBuilder.build()).build());
    }

    private boolean isPublicEndpoint(String path, HttpMethod method) {
        for (String prefix : PUBLIC_PATH_PREFIXES) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }
        return HttpMethod.GET.equals(method) && path.startsWith("/api/media/");
    }

    private Mono<Void> writeError(ServerWebExchange exchange, HttpStatus status, String message, String path) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        ApiError error = ApiError.of(status.value(), status.getReasonPhrase(), message, path);
        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(error);
        } catch (JsonProcessingException e) {
            bytes = ("{\"message\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
        }
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
