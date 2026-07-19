package com.paystream.aop;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.paystream.aop.annotation.Idempotent;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;

@Component @Slf4j @AllArgsConstructor @Aspect
public class IdempotencyAspect {
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    @Around("@annotation(idempotent)")
    public Object enforceIdempotency(ProceedingJoinPoint pjp, Idempotent idempotent) throws Throwable {
        String key = extractIdempotencyKey();
        if(key == null) {
            return pjp.proceed();
        }
        String redisKey = "idempotency:" + key;
        String lockKey = "idempotency:lock:" + key;

        String cachedValue = stringRedisTemplate.opsForValue().get(redisKey);

        if(cachedValue != null) {
            log.info("Idempotecy hit for key : {}",key);
            return objectMapper.readValue(cachedValue,Object.class);
        }
        Boolean acquiredLock = stringRedisTemplate.opsForValue().setIfAbsent(lockKey,"PROCESSING",Duration.ofSeconds(30));
        if (Boolean.FALSE.equals(acquiredLock)) {
            log.warn("Concurrent request detected for key: {}", key);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Request is already being processed. Please try again.");
        }
        Object result = pjp.proceed();

        stringRedisTemplate.opsForValue().set(
                redisKey,
                objectMapper.writeValueAsString(result),
                Duration.ofHours(idempotent.ttlHours())
        );
        return result;
    }

    private String extractIdempotencyKey(){
        try {
            var attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            return attributes == null ? null
                    : attributes.getRequest().getHeader("X-Idempotency-Key");
        }
        catch (Exception e) {
            return null;
        }
    }

}
