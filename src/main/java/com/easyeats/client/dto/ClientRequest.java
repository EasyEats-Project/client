package com.easyeats.client.dto;

import com.easyeats.client.validation.Cnpj;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para cadastro de um cliente (empresa)")
public record ClientRequest(
        @NotBlank(message = "Razão social é obrigatória")
        @Size(max = 150, message = "Razão social deve ter no máximo 150 caracteres")
        @Schema(example = "Acme Alimentos LTDA")
        String razaoSocial,

        @Size(max = 150, message = "Nome fantasia deve ter no máximo 150 caracteres")
        @Schema(example = "Acme")
        String nomeFantasia,

        @NotBlank(message = "CNPJ é obrigatório")
        @Cnpj
        @Schema(description = "CNPJ numérico ou alfanumérico, com ou sem máscara", example = "11.222.333/0001-81")
        String cnpj,

        @NotBlank(message = "E-mail é obrigatório")
        @Email(message = "E-mail inválido")
        @Size(max = 150, message = "E-mail deve ter no máximo 150 caracteres")
        @Schema(example = "contato@acme.com.br")
        String email,

        @Size(max = 20, message = "Telefone deve ter no máximo 20 caracteres")
        @Pattern(regexp = "^[0-9+()\\-\\s]*$", message = "Telefone deve conter apenas dígitos, espaços e + ( ) -")
        @Schema(example = "(48) 3622-0000")
        String telefone
) {
}
