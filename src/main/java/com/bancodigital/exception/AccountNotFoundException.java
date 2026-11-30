package com.bancodigital.exception;

public class AccountNotFoundException extends RuntimeException {

    public AccountNotFoundException(Long id) {
        super("Conta não encontrada: " + id);
    }
}
