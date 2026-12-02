package com.easyeats.client.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Quantidade de estabelecimentos que usam um produto")
public record ProductUsageResponse(
        @Schema(description = "Produto/plano no serviço product", example = "7")
        Long produtoId,
        @Schema(description = "Estabelecimentos que usam o produto", example = "3")
        Long total
) {
}
