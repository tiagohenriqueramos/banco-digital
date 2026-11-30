package com.bancodigital.service;

import com.bancodigital.domain.Account;
import com.bancodigital.domain.Transaction;
import com.bancodigital.domain.TransactionStatus;
import com.bancodigital.event.TransferCompletedEvent;
import com.bancodigital.exception.AccountNotFoundException;
import com.bancodigital.exception.BusinessException;
import com.bancodigital.repository.AccountRepository;
import com.bancodigital.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private AccountRepository accountRepository;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private TransferService service;

    @BeforeEach
    void setUp() {
        service = new TransferService(accountRepository, transactionRepository, eventPublisher);
    }

    @Test
    void transfersAmountAndPublishesEvent() {
        Account from = new Account("Ana", new BigDecimal("100.00"));
        Account to = new Account("Bruno", new BigDecimal("50.00"));
        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(from));
        when(accountRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(to));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        Transaction tx = service.transfer(1L, 2L, new BigDecimal("30.00"));

        assertThat(from.getBalance()).isEqualByComparingTo("70.00");
        assertThat(to.getBalance()).isEqualByComparingTo("80.00");
        assertThat(tx.getStatus()).isEqualTo(TransactionStatus.COMPLETED);

        ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(event.capture());
        assertThat(event.getValue()).isInstanceOf(TransferCompletedEvent.class);
    }

    @Test
    void locksAccountsInAscendingIdOrderRegardlessOfDirection() {
        Account high = new Account("High", new BigDecimal("100.00"));
        Account low = new Account("Low", new BigDecimal("100.00"));
        when(accountRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(high));
        when(accountRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(low));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        service.transfer(5L, 3L, new BigDecimal("10.00"));

        assertThat(high.getBalance()).isEqualByComparingTo("90.00");
        assertThat(low.getBalance()).isEqualByComparingTo("110.00");
        org.mockito.InOrder order = org.mockito.Mockito.inOrder(accountRepository);
        order.verify(accountRepository).findByIdForUpdate(3L);
        order.verify(accountRepository).findByIdForUpdate(5L);
    }

    @Test
    void rejectsInsufficientFundsWithoutChangingBalancesOrPublishing() {
        Account from = new Account("Ana", new BigDecimal("10.00"));
        Account to = new Account("Bruno", new BigDecimal("0.00"));
        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(from));
        when(accountRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(to));

        assertThatThrownBy(() -> service.transfer(1L, 2L, new BigDecimal("50.00")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Saldo insuficiente");

        assertThat(from.getBalance()).isEqualByComparingTo("10.00");
        assertThat(to.getBalance()).isEqualByComparingTo("0.00");
        verify(eventPublisher, never()).publishEvent(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void rejectsTransferToSameAccount() {
        assertThatThrownBy(() -> service.transfer(1L, 1L, new BigDecimal("1.00")))
                .isInstanceOf(BusinessException.class);
        verify(accountRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void throwsNotFoundWhenAccountMissing() {
        when(accountRepository.findByIdForUpdate(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.transfer(1L, 2L, new BigDecimal("1.00")))
                .isInstanceOf(AccountNotFoundException.class);
        verify(eventPublisher, never()).publishEvent(any());
    }
}
