package com.paystream.payment.controller;

import com.paystream.payment.entity.Payment;
import com.paystream.payment.repository.PaymentRepository;
import com.paystream.payment.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@Slf4j@RequiredArgsConstructor
@RequestMapping("/payments")
public class PaymentController {
    private final PaymentService paymentService;
    private final PaymentRepository  paymentRepository;


    @PostMapping
    public ResponseEntity<PaymentService.PaymentResult> initiatePayment(
            @RequestHeader(value = "X-Idempotency-key", required = false)
            String idempotencyKey,
            @Valid PaymentService.PaymentRequest paymentRequest
            ){
        PaymentService.PaymentRequest requestWithKey = new PaymentService.PaymentRequest(
                idempotencyKey!=null ?idempotencyKey : UUID.randomUUID().toString(),
                paymentRequest.fromAccountId(),
                paymentRequest.toAccountId(),
                paymentRequest.amount(),
                paymentRequest.currency()
        );

        PaymentService.PaymentResult result = paymentService.initiatePayment(requestWithKey);

        HttpStatus status = "QUEUED".equals(result.status()) ? HttpStatus.ACCEPTED : HttpStatus.OK;

        return ResponseEntity.status(status).body(result);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Payment> getPayment(@PathVariable UUID id){
        return paymentRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<Payment>> listPayments(@RequestParam UUID fromAccountId){
        return ResponseEntity.ok(paymentRepository.findByFromAccountIdOrderByCreatedAtDesc(fromAccountId));
    }

    @GetMapping("/health/circuit-breaker")
    public ResponseEntity<Map<String,Object>> circuitBreakerStatus(){
        return ResponseEntity.ok(
                Map.of("message", "Check /actuator/circuitbreakers for full state",
                        "actuatorUrl", "http://localhost:8082/actuator/circuitbreakers"
                )
        );
    }

}
