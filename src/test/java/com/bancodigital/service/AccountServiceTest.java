package com.bancodigital.service;

import com.bancodigital.domain.Account;
import com.bancodigital.exception.AccountNotFoundException;
import com.bancodigital.repository.AccountRepository;
import com.bancodigital.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;
    @Mock
    private TransactionRepository transactionRepository;

    private AccountService service;

    @BeforeEach
    void setUp() {
        service = new AccountService(accountRepository, transactionRepository);
    }

    @Test
    void createPersistsAccountWithInitialBalance() {
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        Account account = service.create("Ana", new BigDecimal("250.00"));

        assertThat(account.getName()).isEqualTo("Ana");
        assertThat(account.getBalance()).isEqualByComparingTo("250.00");
    }

    @Test
    void findByIdThrowsWhenMissing() {
        when(accountRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(9L))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void findTransactionsValidatesAccountExistsFirst() {
        when(accountRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findTransactions(9L, 0, 10))
                .isInstanceOf(AccountNotFoundException.class);
        verify(transactionRepository, org.mockito.Mockito.never())
                .findByFromAccountIdOrToAccountIdOrderByCreatedAtDesc(anyLong(), anyLong(), any());
    }

    @Test
    void findTransactionsReturnsPageWhenAccountExists() {
        when(accountRepository.findById(1L)).thenReturn(Optional.of(new Account("Ana", BigDecimal.ZERO)));
        Page<com.bancodigital.domain.Transaction> page = new PageImpl<>(java.util.List.of());
        when(transactionRepository.findByFromAccountIdOrToAccountIdOrderByCreatedAtDesc(anyLong(), anyLong(), any()))
                .thenReturn(page);

        assertThat(service.findTransactions(1L, 0, 10)).isSameAs(page);
    }
}
