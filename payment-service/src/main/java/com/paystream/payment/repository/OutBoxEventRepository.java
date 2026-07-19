package com.paystream.payment.repository;

import com.paystream.payment.entity.OutboxEvent;
import io.github.resilience4j.retry.annotation.Retry;
import io.lettuce.core.dynamic.annotation.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface OutBoxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    List<OutboxEvent> findByStatusOrderByCreatedAtAsc(OutboxEvent.OutboxStatus status);

    @Query("Select o from OutboxEvent o where o.status = 'FAILED' AND o.retryCount< :maxRetries order by o.createdAt ASC")
    List<OutboxEvent> fetchRetryableEvents(@Param("maxRetries") int maxRetries);

    @Modifying
    @Query("Update OutboxEvent o SET o.status = 'PUBLISHED', o.publishedAt=CURRENT_TIMESTAMP where o.id= :id")
    void markAsPublished(@Param("id") UUID id);


    @Modifying
    @Query("Update OutboxEvent o set o.status = 'FAILED', o.publishedAt=CURRENT_TIMESTAMP where o.id=:id")
    void markAsFailed(@Param("id") UUID id);

}

