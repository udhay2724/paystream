package com.paystream.account.service;

import com.paystream.account.entity.Account;
import com.paystream.account.repository.AccountRepository;
import com.paystream.aop.annotation.Monitored;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class WalletService {

    private final AccountRepository accountRepository;

    @Cacheable(value = "balance", key = "#accountId", unless = "result == null")
    @Monitored("get-balance")
    @Transactional(readOnly = true)
    public BigDecimal getBalance(UUID accountId){
        return accountRepository.findBalanceById(accountId).orElseThrow(
                () -> new RuntimeException("Account with id: " + accountId + " not found")
        );
    }

    @Transactional(
            propagation = Propagation.REQUIRES_NEW,
            isolation = Isolation.REPEATABLE_READ,
            rollbackFor = Exception.class
    )
    @Monitored("debit-wallet")
    @Retryable(
            retryFor = org.springframework.orm.ObjectOptimisticLockingFailureException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 5000,multiplier = 2)
    )
    public DebitResult debit(UUID accountId, BigDecimal amount){
        Account account = accountRepository.findById(accountId).orElseThrow(
                ()-> new RuntimeException("Account with id: " + accountId + " not found")
        );

        if(account.getStatus() != Account.AccountStatus.ACTIVE){
            throw new RuntimeException("Account with id: " + accountId + " not active");
        }

        if(account.getBalance().compareTo(amount) < 0){
            throw new RuntimeException("Insufficient funds");
        }

        account.setBalance(account.getBalance().subtract(amount));
        Account updatedAccount = accountRepository.save(account);


        log.info("Debited {} from account {} . New Balance {}", amount, accountId, updatedAccount.getBalance());
        return new DebitResult(updatedAccount.getId(), updatedAccount.getBalance(), updatedAccount.getCurrency());
    }

    @CacheEvict(value="balance", key = "#accountId")
    public void evictBalanceCache(UUID accountId){
        //annotation does all the work
    }

    public record DebitResult(UUID accountId, BigDecimal newBalance, String currency){}

    public static class InsufficientBalanceException extends RuntimeException {
        public InsufficientBalanceException(String message) {super(message);}
    }
}
