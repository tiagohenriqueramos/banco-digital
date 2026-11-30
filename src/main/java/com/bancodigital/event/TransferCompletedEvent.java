package com.bancodigital.event;

import java.math.BigDecimal;

public record TransferCompletedEvent(
        Long transactionId,
        Long fromAccountId,
        Long toAccountId,
        BigDecimal amount) {
}
