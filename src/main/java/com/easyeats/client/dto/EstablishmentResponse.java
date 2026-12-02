package com.easyeats.client.dto;

import com.easyeats.client.model.Establishment;
import com.easyeats.client.model.EstablishmentStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Estabelecimento de um cliente")
public record EstablishmentResponse(
        @Schema(description = "Identificador único", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        UUID id,
        @Schema(description = "Cliente (empresa) dono do estabelecimento")
        UUID clientId,
        @Schema(example = "Pizzaria Acme - Centro")
        String nome,
        @Schema(example = "Florianópolis", nullable = true)
        String cidade,
        @Schema(example = "SC", nullable = true)
        String uf,
        @Schema(example = "(48) 3622-0000", nullable = true)
        String telefone,
        @Schema(description = "Produto/plano atual, no serviço product", example = "7")
        Long produtoId,
        @Schema(example = "ATIVO")
        EstablishmentStatus status,
        @Schema(description = "Data de cadastro (UTC)")
        Instant dataCadastro,
        @Schema(description = "Data da última atualização (UTC)")
        Instant dataAtualizacao
) {
    public static EstablishmentResponse from(Establishment e) {
        return new EstablishmentResponse(
                e.getId(),
                e.getClientId(),
                e.getNome(),
                e.getCidade(),
                e.getUf(),
                e.getTelefone(),
                e.getProdutoId(),
                e.getStatus(),
                e.getDataCadastro(),
                e.getDataAtualizacao());
    }
}
