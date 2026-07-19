package com.paystream.gateway.cotroller;

import com.paystream.gateway.config.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final JwtUtil jwtUtil;

    @PostMapping("/token")
    public Mono<Map<String,String>> getToken(@RequestBody Map<String, String> body) {
        String userId  = body.getOrDefault("userId","dev-user");
        String role = body.getOrDefault("role","USER");
        String token = jwtUtil.generate(userId,role);
        return Mono.just(Map.of(
                "userId",userId,
                "role",role,
                "token",token,
                "expiresIn","24h"));

    }
}
