package com.paystream.gateway.config;

import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;

@Configuration
public class GatewayConfig {

    @Bean
    public RedisRateLimiter redisRateLimiter() {
        return new RedisRateLimiter(10,20,1);
    }

    @Bean
    public RouteLocator routeLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                //Account service
                .route("account-service",r->r.path("/accounts/**")
                        .filters(f->f.addRequestHeader("X-gateway","paystream-gateway")
                                .preserveHostHeader()
                                .requestRateLimiter(c->c.setRateLimiter(redisRateLimiter())
                                        .setKeyResolver(k-> ReactiveSecurityContextHolder.getContext()
                                                .map(ctx-> ctx.getAuthentication().getName())
                                                .defaultIfEmpty("anonymous")))
                                .retry(r2->r2.setRetries(1)
                                        .setStatuses(HttpStatus.SERVICE_UNAVAILABLE)))

                        .uri("http://localhost:8081"))
                //Payment Service
                .route("payment-service", r -> r.path("/payments/**")
                        .filters(f->f.addRequestHeader("X-gateway","paystream-gateway").preserveHostHeader()
                                .requestRateLimiter(c-> c.setRateLimiter(redisRateLimiter())
                                        .setKeyResolver(exchange -> ReactiveSecurityContextHolder
                                                .getContext().map(ctx-> ctx.getAuthentication().getName())
                                                .defaultIfEmpty("anonymous"))))
                        .uri("http://localhost:8082"))
                //Transaction service
                .route("transaction-service",r->r.path("/transactions/**")
                        .filters(f->f.addRequestHeader("X-gateway","paystream-gateway")
                                .preserveHostHeader()
                                .requestRateLimiter(c-> c.setRateLimiter(redisRateLimiter())
                                        .setKeyResolver(exchange -> ReactiveSecurityContextHolder
                                                .getContext().map(ctx-> ctx.getAuthentication().getName())
                                                .defaultIfEmpty("anonymous"))))
                        .uri("http://localhost:8083"))

                .build();
    }
}
