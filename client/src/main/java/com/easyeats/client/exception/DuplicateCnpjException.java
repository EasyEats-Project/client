package com.easyeats.client.exception;

public class DuplicateCnpjException extends RuntimeException {

    public DuplicateCnpjException(String cnpj) {
        super("Já existe um cliente cadastrado com o CNPJ " + cnpj);
    }
}
