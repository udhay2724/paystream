package com.paystream.gateway.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {


    private final SecretKey secretKey;
    private final long expiryMs;

    public JwtUtil(
            @Value("${spring.security.jwt.secret}") String secretKey,
            @Value("${spring.security.jwt.expiry-hours}")int expiryMs
    ){
        this.secretKey = Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));

        this.expiryMs = expiryMs * 3600_000L;
    }


    public String generate(String userId, String role){
        return Jwts.builder()
                .subject(userId)
                .claim("role",role)
                .issuedAt(new Date())
                .signWith(secretKey)
                .expiration(new Date(System.currentTimeMillis()+expiryMs))
                .compact();
    }

    public Claims validate(String token){
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseClaimsJws(token)
                .getPayload();

    }

    public boolean isValid(String token){
        try{
            validate(token);
            return true;
        } catch (JwtException e){return false;}
    }




}
