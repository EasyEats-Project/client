package com.easyeats.client.dto;

import com.easyeats.client.model.Client;
import com.easyeats.client.model.ClientStatus;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Cliente (empresa) cadastrado")
public record ClientResponse(
        @Schema(description = "Identificador único", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        UUID id,
        @Schema(example = "Acme Alimentos LTDA")
        String razaoSocial,
        @Schema(example = "Acme", nullable = true)
        String nomeFantasia,
        @Schema(description = "CNPJ normalizado", example = "11222333000181")
        String cnpj,
        @Schema(example = "contato@acme.com.br")
        String email,
        @Schema(example = "(48) 3622-0000", nullable = true)
        String telefone,
        @Schema(description = "Situação do cliente", example = "ATIVO")
        ClientStatus status,
        @Schema(description = "Data de cadastro (UTC)", example = "2025-01-15T12:30:00Z")
        Instant dataCadastro,
        @Schema(description = "Data da última atualização (UTC)", example = "2025-01-16T09:00:00Z")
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
