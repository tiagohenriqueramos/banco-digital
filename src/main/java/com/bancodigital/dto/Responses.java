package com.bancodigital.dto;

import com.bancodigital.domain.Account;
import com.bancodigital.domain.Transaction;
import com.bancodigital.domain.TransactionStatus;

import java.math.BigDecimal;
import java.time.Instant;

public final class Responses {

    private Responses() {
    }

    public record AccountResponse(Long id, String name, BigDecimal balance) {

        public static AccountResponse from(Account account) {
            return new AccountResponse(account.getId(), account.getName(), account.getBalance());
        }
    }

    public record TransactionResponse(
            Long id,
            Long fromAccountId,
            Long toAccountId,
            BigDecimal amount,
            TransactionStatus status,
            Instant createdAt) {

        public static TransactionResponse from(Transaction t) {
            return new TransactionResponse(t.getId(), t.getFromAccountId(), t.getToAccountId(),
                    t.getAmount(), t.getStatus(), t.getCreatedAt());
        }
    }
}
