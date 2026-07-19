package com.paystream.payment.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.paystream.aop.annotation.Idempotent;
import com.paystream.aop.annotation.Monitored;
import com.paystream.payment.entity.OutboxEvent;
import com.paystream.payment.entity.Payment;
import com.paystream.payment.repository.OutBoxEventRepository;
import com.paystream.payment.repository.PaymentRepository;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.retry.annotation.Retryable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service@Slf4j
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OutBoxEventRepository outBoxEventRepository;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;
    private final OutboxPublisher outboxPublisher;


    @Idempotent
    @Monitored("initiate-payment")
    @Transactional
    public PaymentResult initiatePayment(PaymentRequest paymentRequest) {
        Payment payment = Payment.builder()
                .idempotencyKey(paymentRequest.idempotencyKey())
                .fromAccountId(paymentRequest.fromAccountId())
                .toAccountId(paymentRequest.toAccountId())
                .amount(paymentRequest.amount())
                .currency(paymentRequest.currency())
                .status(Payment.PaymentStatus.PENDING)
                .build();
        payment =  paymentRepository.save(payment);
        debitAccount(payment.getFromAccountId(),payment.getAmount());
        payment.setStatus(Payment.PaymentStatus.COMPLETED);
        paymentRepository.save(payment);

        OutboxEvent outboxEvent = OutboxEvent.builder()
                .eventType("PaymentInitiated")
                .topic("payments.v1")
                .payload(toJson(new PaymentInitiatedEvent(payment.getId(),
                        payment.getAmount(),
                        payment.getFromAccountId(),
                        payment.getFromAccountId())))
                .status(OutboxEvent.OutboxStatus.PENDING)
                .createdAt(Instant.now())
                .retryCount(0)
                .build();

        outBoxEventRepository.save(outboxEvent);
        return new PaymentResult(payment.getId(),payment.getStatus().name());
    }

    @Scheduled(fixedDelay = 500)
    @Transactional
    public void publishPendingOutboxEvents() {
        outboxPublisher.publishPending();
    }

    @Monitored("debit-account")
    @CircuitBreaker(name = "bankAdapter", fallbackMethod = "queueForRetry")
    @Retry(name = "bankAdapter")
    @Bulkhead(name = "bankAdapter")
    private void debitAccount(UUID accountId, BigDecimal amount) {
        String url = "http://localhost:8081/accounts/" + accountId + "/debit";
        restTemplate.postForObject(url, new DebitRequest(amount), Object.class);


    }

    private void queueForRetry(UUID accountId, BigDecimal amount, Exception ex) {
        log.warn("Circuit OPEN for bankAdapter, queuing debit for retry. Error: {}", ex.getMessage());
    }

    private String toJson(Object obj) {
        try { return objectMapper.writeValueAsString(obj); }
        catch (Exception e) { throw new RuntimeException(e); }

    }


    public record PaymentRequest(String idempotencyKey, UUID fromAccountId, UUID toAccountId,
                                 BigDecimal amount, String currency) {}
    public record PaymentResult(UUID paymentId, String status){}
    public record PaymentInitiatedEvent(UUID paymentId, BigDecimal amount,
                                        UUID fromAccoutId, UUID toAccountId){}
    public record DebitRequest(BigDecimal amount){}


}
