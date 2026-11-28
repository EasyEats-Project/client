package com.easyeats.client.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.data.domain.Page;

import java.util.List;

/** Contrato de paginação estável, independente da serialização interna do Spring Data. */
public record PageResponse<T>(
        @Schema(description = "Itens da página")
        List<T> content,
        @Schema(description = "Número da página atual (inicia em 0)", example = "0")
        int page,
        @Schema(description = "Tamanho da página", example = "20")
        int size,
        @Schema(description = "Total de itens", example = "42")
        long totalElements,
        @Schema(description = "Total de páginas", example = "3")
        int totalPages
) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
