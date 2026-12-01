package com.easyeats.client.dto;

import com.easyeats.client.model.EstablishmentPlanHistory;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Período em que um estabelecimento usou um produto/plano")
public record PlanHistoryResponse(
        @Schema(description = "Produto/plano no serviço product", example = "7")
        Long produtoId,
        @Schema(description = "Início do período (UTC)")
        Instant dataInicio,
        @Schema(description = "Fim do período (UTC). Nulo no período atual.", nullable = true)
        Instant dataFim
) {
    public static PlanHistoryResponse from(EstablishmentPlanHistory h) {
        return new PlanHistoryResponse(h.getProdutoId(), h.getDataInicio(), h.getDataFim());
    }
}
