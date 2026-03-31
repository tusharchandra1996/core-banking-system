package com.banking.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Global filter that:
 * 1. Validates JWT presence (unauthenticated requests are rejected by Spring Security before this)
 * 2. Forwards user identity headers to downstream services
 * 3. Injects a correlation/trace ID on every request
 */
@Component
@Slf4j
public class AuthenticationFilter implements GlobalFilter, Ordered {

    private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
    private static final String USER_ID_HEADER = "X-User-ID";
    private static final String USER_ROLES_HEADER = "X-User-Roles";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // Add correlation ID
        String correlationId = exchange.getRequest().getHeaders()
                .getFirst(CORRELATION_ID_HEADER);
        if (correlationId == null) {
            correlationId = UUID.randomUUID().toString();
        }
        final String finalCorrelationId = correlationId;

        return ReactiveSecurityContextHolder.getContext()
                .map(SecurityContext::getAuthentication)
                .flatMap(auth -> {
                    ServerWebExchange mutatedExchange = addUserHeaders(exchange, auth, finalCorrelationId);
                    log.debug("Request [{}] {} -> {} correlationId={}",
                            auth.getName(),
                            exchange.getRequest().getMethod(),
                            exchange.getRequest().getPath(),
                            finalCorrelationId);
                    return chain.filter(mutatedExchange);
                })
                .switchIfEmpty(
                    // Anonymous (public) endpoints
                    chain.filter(exchange.mutate()
                        .request(r -> r.header(CORRELATION_ID_HEADER, finalCorrelationId))
                        .build())
                );
    }

    private ServerWebExchange addUserHeaders(ServerWebExchange exchange,
                                              Authentication auth,
                                              String correlationId) {
        String userId = auth.getName();
        String roles = auth.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .reduce((a, b) -> a + "," + b)
                .orElse("");

        return exchange.mutate()
                .request(r -> r
                    .header(CORRELATION_ID_HEADER, correlationId)
                    .header(USER_ID_HEADER, userId)
                    .header(USER_ROLES_HEADER, roles)
                    .header(HttpHeaders.AUTHORIZATION, // pass JWT downstream
                        exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION))
                )
                .build();
    }

    @Override
    public int getOrder() {
        return -100; // Run early in the filter chain
    }
}

