package com.paystream.account;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.retry.annotation.EnableRetry;



@SpringBootApplication
@EnableCaching        // enables @Cacheable, @CacheEvict, @CachePut
@EnableJpaAuditing    // enables @CreatedDate, @LastModifiedDate on entities
@EnableRetry          // enables @Retryable on service methods
public class AccountServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AccountServiceApplication.class, args);
    }

}