package com.paystream.gateway.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.server.WebFilter;

import java.util.List;

@Configuration
@EnableWebFluxSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtUtil jwtUtil;

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {

        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(ex -> ex
                        .pathMatchers("/auth/**"
                                ,"/actuator/health",
                                "/actuator/prometheus").permitAll()
                        .anyExchange().authenticated())
                .addFilterBefore(jwtAuthFilter(), SecurityWebFiltersOrder.AUTHENTICATION)
                .build();
    }

    @Bean
    public WebFilter jwtAuthFilter() {
        return ((exchange, chain) -> {
            String authHeader = exchange.getRequest()
                    .getHeaders().getFirst("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return chain.filter(exchange);
            }

            String authToken = authHeader.substring(7);
            if(!jwtUtil.isValid(authToken)){
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                return exchange.getResponse().setComplete();
            }

            var claims = jwtUtil.validate(authToken);
            String userId = claims.getSubject();
            String role =  claims.get("role", String.class);

            var auth = new UsernamePasswordAuthenticationToken(userId, null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase())));

            var mutateRequest = exchange.getRequest().mutate()
                    .header("X-User-Id", userId)
                    .header("X-User-Role", role)
                    .build();

            var mutateExchange = exchange.mutate().request(mutateRequest).build();
            return chain.filter(mutateExchange)
                    .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));
        });
    }


    /*@Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(
                        exchange -> exchange
                                .pathMatchers("/auth/**"
                                ,"/actuator/health",
                                        "/actuator/prometheus").permitAll()
                                .anyExchange().authenticated())
                .oauth2ResourceServer( oauth2-> oauth2.jwt(Customizer.withDefaults()))
                .build();
    }*/
}
