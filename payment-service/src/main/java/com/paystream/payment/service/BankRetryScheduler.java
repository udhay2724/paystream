package com.paystream.payment.service;

import com.paystream.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

@Component@Slf4j@RequiredArgsConstructor
public class BankRetryScheduler {
    private final StringRedisTemplate stringRedisTemplate;
    private final PaymentRepository paymentRepository;
    private final BankAdapterClient bankAdapterClient;

    @Scheduled(fixedDelay = 30_000)
    public void retryQueuedPayments(){
        long now = System.currentTimeMillis();
        Set<String> duePayments = stringRedisTemplate.opsForZSet().rangeByScore("bank-retry-queue",0,now);
        if(duePayments==null ||duePayments.isEmpty()){return ;}
        for(String paymentId : duePayments){
            paymentRepository.findById(UUID.fromString(paymentId))
                    .ifPresent(payment -> {
                        try{
                            BankAdapterClient.BankResponse response = bankAdapterClient.submitPayment(payment);
                            if(!response.isQueued()){
                                stringRedisTemplate.opsForZSet().remove("bank-retry-queue",paymentId);
                            }
                        }catch (Exception e){
                            log.warn("Retry still waiting for payment {} for retry. Error: {}",paymentId, e.getMessage());
                            stringRedisTemplate.opsForZSet().add("bank-retry-queue",paymentId,System.currentTimeMillis()+60_000);
                        }
                    });
        }
    }
}
