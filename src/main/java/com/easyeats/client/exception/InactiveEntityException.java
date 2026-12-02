package com.easyeats.client.exception;

/** Operação recusada porque o cliente ou o estabelecimento está inativo (resposta 409). */
public class InactiveEntityException extends RuntimeException {
    public InactiveEntityException(String message) {
        super(message);
    }
}
