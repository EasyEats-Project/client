package com.easyeats.client.exception;

import java.util.UUID;

public class EstablishmentNotFoundException extends RuntimeException {
    public EstablishmentNotFoundException(UUID id) {
        super("Estabelecimento não encontrado: " + id);
    }
}
