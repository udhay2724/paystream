package com.paystream.payment.service;

import com.paystream.payment.entity.OutboxEvent;
import com.paystream.payment.repository.OutBoxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
public class OutboxPublisher {

    private final OutBoxEventRepository outBoxEventRepository;
    private final KafkaTemplate<String, Object>  kafkaTemplate;


    public void publishPending(){
        List<OutboxEvent> pending = outBoxEventRepository.findByStatusOrderByCreatedAtAsc(OutboxEvent.OutboxStatus.PENDING);
        if (pending.isEmpty()) {return ;}
        for(OutboxEvent event : pending){
            publishEvent(event);
        }
        List<OutboxEvent> retryable = outBoxEventRepository.fetchRetryableEvents(5);
        for(OutboxEvent event : retryable){
            publishEvent(event);
        }

    }


    @Transactional
    public void publishEvent(OutboxEvent event){
        kafkaTemplate.send(event.getTopic(), event.getId().toString(),event.getPayload())
                .whenComplete((res, ex) ->{
                    if(ex ==null){
                        outBoxEventRepository.markAsPublished(event.getId());
                        log.info("Published outbox event {} to topic {}",
                                event.getId(), event.getTopic());
                    }
                    else {
                        outBoxEventRepository.markAsFailed(event.getId());
                        log.error("Failed to Publish event {} to topic {}",
                                event.getId(), event.getTopic());
                    }
                });
    }


}
