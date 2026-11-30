package com.bancodigital.config;

import com.bancodigital.domain.Account;
import com.bancodigital.repository.AccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

/**
 * Carga inicial de clientes para facilitar testes manuais.
 * Desative com banco.seed.enabled=false.
 */
@Configuration
@ConditionalOnProperty(name = "banco.seed.enabled", havingValue = "true")
public class DataSeeder {

    @Bean
    CommandLineRunner seedAccounts(AccountRepository accountRepository) {
        return args -> {
            if (accountRepository.count() > 0) {
                return;
            }
            accountRepository.save(new Account("Ana Silva", new BigDecimal("1000.00")));
            accountRepository.save(new Account("Bruno Costa", new BigDecimal("500.00")));
            accountRepository.save(new Account("Carla Souza", new BigDecimal("2500.50")));
            accountRepository.save(new Account("Diego Lima", new BigDecimal("0.00")));
            accountRepository.save(new Account("Elisa Rocha", new BigDecimal("10000.00")));
        };
    }
}
