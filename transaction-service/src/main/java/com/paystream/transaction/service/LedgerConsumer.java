package com.paystream.transaction.service;

import com.paystream.aop.annotation.Monitored;
import com.paystream.transaction.entity.LedgerEntry;
import com.paystream.transaction.repository.LedgerEntryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.KafkaListeners;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Headers;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Service@Slf4j@RequiredArgsConstructor
public class LedgerConsumer {

    private final LedgerEntryRepository ledgerEntryRepository;


    @KafkaListener(topics = "payments.v1",
                    groupId = "transaction-service",
                    containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    @Monitored("consume-payment-event")
    public void onPaymentInitated(@Payload Map<String, Object> event,
                                  @Headers Map<String, String> headers,
                                  Acknowledgment acknowledgment) {

        Integer partition = Integer.parseInt(headers.get(KafkaHeaders.RECEIVED_PARTITION));
        Long offset = Long.parseLong(headers.get(KafkaHeaders.OFFSET));

        String paymentIdStr = event.get("paymentId").toString();
        UUID paymentId = UUID.fromString(paymentIdStr);


        log.info("Received Payment Initiated : PaymentId = {} , parition = {}, offset = {}", paymentId, partition, offset);

        if (ledgerEntryRepository.existsByPaymentId(paymentId)) {
            log.warn("Duplicate event for Payment Id : {} skipping", paymentId);
            acknowledgment.acknowledge();
            return;
        }
        try{
            LedgerEntry ledgerEntry = LedgerEntry.builder()
                    .paymentId(paymentId)
                    .fromAccountId(UUID.fromString(event.get("fromAccountId").toString()))
                    .toAccountId(UUID.fromString(event.get("toAccountId").toString()))
                    .amount(new BigDecimal(event.get("amount").toString()))
                    .currency(event.get("currency").toString())
                    .status(LedgerEntry.EntryStatus.COMPLETED)
                    .kafkaTopic("payments.v1")
                    .kafkaPartition(partition)
                    .kafkaOffset(offset)
                    .build();


            ledgerEntryRepository.save(ledgerEntry);
            log.info("Ledger entry saved for payment id : {} ", paymentId);
        } catch (DataIntegrityViolationException ex){
            log.warn("Unique constraint prevented duplicate ledger entry: {}", paymentId);
        }
        acknowledgment.acknowledge();

    }
}
