package com.easyeats.client.exception;

import java.util.UUID;

public class ClientNotFoundException extends RuntimeException {

    public ClientNotFoundException(UUID id) {
        super("Cliente não encontrado: " + id);
    }
}
