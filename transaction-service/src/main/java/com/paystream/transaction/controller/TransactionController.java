package com.paystream.transaction.controller;

import com.paystream.transaction.repository.LedgerEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final LedgerEntryRepository ledgerEntryRepository;

}
