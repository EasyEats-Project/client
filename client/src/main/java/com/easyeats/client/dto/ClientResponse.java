package com.easyeats.client.dto;

import com.easyeats.client.model.Client;
import com.easyeats.client.model.ClientStatus;

import java.time.Instant;
import java.util.UUID;

public record ClientResponse(
        UUID id,
        String razaoSocial,
        String nomeFantasia,
        String cnpj,
        String email,
        String telefone,
        ClientStatus status,
        Instant dataCadastro,
        Instant dataAtualizacao
) {

    public static ClientResponse from(Client client) {
        return new ClientResponse(
                client.getId(),
                client.getRazaoSocial(),
                client.getNomeFantasia(),
                client.getCnpj(),
                client.getEmail(),
                client.getTelefone(),
                client.getStatus(),
                client.getDataCadastro(),
                client.getDataAtualizacao());
    }
}
