package com.bancodigital.service;

import com.bancodigital.domain.Account;
import com.bancodigital.domain.Transaction;
import com.bancodigital.exception.AccountNotFoundException;
import com.bancodigital.repository.AccountRepository;
import com.bancodigital.repository.TransactionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    public AccountService(AccountRepository accountRepository, TransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public Account create(String name, BigDecimal initialBalance) {
        return accountRepository.save(new Account(name, initialBalance));
    }

    @Transactional(readOnly = true)
    public List<Account> findAll() {
        return accountRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Account findById(Long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public Page<Transaction> findTransactions(Long accountId, int page, int size) {
        findById(accountId);
        return transactionRepository.findByFromAccountIdOrToAccountIdOrderByCreatedAtDesc(
                accountId, accountId, PageRequest.of(page, size));
    }
}
