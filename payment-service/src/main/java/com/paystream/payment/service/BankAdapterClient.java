package com.paystream.payment.service;

import com.paystream.payment.entity.Payment;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;

@Service
@Slf4j
@RequiredArgsConstructor
public class BankAdapterClient {

    private final RestTemplate restTemplate;
    private final StringRedisTemplate stringRedisTemplate;

    @Value("${paystream.bank-api-url:http://mock-bank-api:9999}")
    private String bankApiUrl;

    @CircuitBreaker(name="bankAdapter",fallbackMethod = "queryForRetry")
    @Retry(name = "bankAdapter")
    @Bulkhead(name = "bankAdapter")
    public BankResponse submitPayment(Payment payment){
        log.info("submitting payment {} to bank Api", payment.getId());
        BankRequest request = new BankRequest(
                payment.getId().toString(),payment.getFromAccountId().toString(),payment.getToAccountId().toString(),payment.getAmount(),payment.getCurrency());

        BankResponse response = restTemplate.postForObject(bankApiUrl+"/submit", request, BankResponse.class);
        return response;
    }

    public BankResponse queryForRetry(Payment payment, Exception ex){
        String redisKey = "bank-retry-queue";
        double retryAt = System.currentTimeMillis()+60_000;

        stringRedisTemplate.opsForZSet().add(redisKey,payment.getId().toString(),retryAt);
        return BankResponse.queued(payment.getId().toString());
    }

    public record BankRequest(String paymentId, String fromAccount, String toAccount,
                              BigDecimal amount, String currency){}


    public record BankResponse(String reference, String status){
        public static BankResponse queued(String paymentId){
            return new BankResponse(paymentId, "QUEUED");
        }
        public boolean isQueued() {
            return "QUEUED".equals(status);
        }

    }
}
