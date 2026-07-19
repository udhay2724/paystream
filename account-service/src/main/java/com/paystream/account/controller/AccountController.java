package com.paystream.account.controller;

import com.paystream.account.service.WalletService;
import com.paystream.account.service.WalletService.DebitResult;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final WalletService walletService;

    @GetMapping("/{id}/balance")
    public ResponseEntity<BigDecimal> getBalance(@PathVariable UUID id){
        return ResponseEntity.ok(walletService.getBalance(id));
    }

    @PostMapping("/{id}/debit")
    public ResponseEntity<DebitResult> debit(@PathVariable UUID id,
                                             @RequestBody DebitRequest debitRequest){
        return ResponseEntity.ok(walletService.debit(id,debitRequest.amount()));
    }

    public record DebitRequest(BigDecimal amount) {}
}
