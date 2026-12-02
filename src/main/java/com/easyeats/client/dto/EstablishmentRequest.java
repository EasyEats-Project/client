package com.easyeats.client.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados de um estabelecimento. Trocar o produto registra o histórico de planos.")
public record EstablishmentRequest(
        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 150, message = "Nome deve ter no máximo 150 caracteres")
        @Schema(example = "Pizzaria Acme - Centro")
        String nome,

        @Size(max = 100, message = "Cidade deve ter no máximo 100 caracteres")
        @Schema(example = "Florianópolis", nullable = true)
        String cidade,

        @Pattern(regexp = "^$|^[A-Za-z]{2}$", message = "UF deve ter 2 letras")
        @Schema(example = "SC", nullable = true)
        String uf,

        @Size(max = 20, message = "Telefone deve ter no máximo 20 caracteres")
        @Pattern(regexp = "^[0-9+()\\-\\s]*$", message = "Telefone deve conter apenas dígitos, espaços e + ( ) -")
        @Schema(example = "(48) 3622-0000", nullable = true)
        String telefone,

        @NotNull(message = "Produto é obrigatório")
        @Positive(message = "Produto inválido")
        @Schema(description = "Identificador do produto/plano no serviço product", example = "7")
        Long produtoId
) {
}
