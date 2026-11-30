package com.bancodigital.service;

import com.bancodigital.domain.Account;
import com.bancodigital.domain.Transaction;
import com.bancodigital.domain.TransactionStatus;
import com.bancodigital.event.TransferCompletedEvent;
import com.bancodigital.exception.AccountNotFoundException;
import com.bancodigital.exception.BusinessException;
import com.bancodigital.repository.AccountRepository;
import com.bancodigital.repository.TransactionRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class TransferService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final ApplicationEventPublisher eventPublisher;

    public TransferService(AccountRepository accountRepository,
                           TransactionRepository transactionRepository,
                           ApplicationEventPublisher eventPublisher) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Transaction transfer(Long fromAccountId, Long toAccountId, BigDecimal amount) {
        if (fromAccountId.equals(toAccountId)) {
            throw new BusinessException("Conta de origem e destino devem ser diferentes");
        }

        // Bloqueia as duas contas sempre na mesma ordem (menor ID primeiro).
        // Isso evita deadlock quando A->B e B->A acontecem ao mesmo tempo.
        Long firstId = Math.min(fromAccountId, toAccountId);
        Long secondId = Math.max(fromAccountId, toAccountId);
        Account first = lockAccount(firstId);
        Account second = lockAccount(secondId);
        Account source = fromAccountId.equals(firstId) ? first : second;
        Account target = fromAccountId.equals(firstId) ? second : first;

        if (source.getBalance().compareTo(amount) < 0) {
            throw new BusinessException("Saldo insuficiente na conta " + fromAccountId);
        }

        source.debit(amount);
        target.credit(amount);

        Transaction transaction = transactionRepository.save(
                new Transaction(fromAccountId, toAccountId, amount, TransactionStatus.COMPLETED));

        eventPublisher.publishEvent(new TransferCompletedEvent(
                transaction.getId(), fromAccountId, toAccountId, amount));

        return transaction;
    }

    private Account lockAccount(Long id) {
        return accountRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new AccountNotFoundException(id));
    }
}
