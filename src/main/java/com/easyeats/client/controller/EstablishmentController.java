package com.easyeats.client.controller;

import com.easyeats.client.dto.EstablishmentRequest;
import com.easyeats.client.dto.EstablishmentResponse;
import com.easyeats.client.dto.PlanHistoryResponse;
import com.easyeats.client.dto.ProductUsageResponse;
import com.easyeats.client.model.EstablishmentStatus;
import com.easyeats.client.service.EstablishmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * Estabelecimentos de um cliente. Cada estabelecimento usa um produto/plano do serviço product.
 */
@RestController
@RequestMapping("/client")
@RequiredArgsConstructor
@Tag(name = "Estabelecimentos", description = "Estabelecimentos de um cliente e o produto/plano que cada um usa")
public class EstablishmentController {

    private static final String PROBLEM_JSON = "application/problem+json";

    private final EstablishmentService service;

    @PostMapping("/{clientId}/establishments")
    @Operation(summary = "Cadastra um estabelecimento do cliente (sempre ATIVO)",
            description = "Vincula o estabelecimento a um produto/plano e abre o histórico de planos. "
                    + "O cliente precisa estar ATIVO.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Estabelecimento criado",
                    content = @Content(schema = @Schema(implementation = EstablishmentResponse.class))),
            @ApiResponse(responseCode = "400", description = "Dados inválidos",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Cliente não encontrado",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Cliente inativo",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<EstablishmentResponse> create(
            @Parameter(description = "Identificador do cliente (UUID)") @PathVariable("clientId") UUID clientId,
            @RequestBody @Valid EstablishmentRequest request) {
        EstablishmentResponse created = service.create(clientId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{clientId}/establishments")
    @Operation(summary = "Lista os estabelecimentos do cliente, ordenados por nome",
            description = "Sem paginação: um cliente tem poucos estabelecimentos. Filtro opcional por status.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de estabelecimentos"),
            @ApiResponse(responseCode = "404", description = "Cliente não encontrado",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    })
    public List<EstablishmentResponse> list(
            @PathVariable("clientId") UUID clientId,
            @Parameter(description = "Filtra pelo status") @RequestParam(name = "status", required = false) EstablishmentStatus status) {
        return service.list(clientId, status);
    }

    @GetMapping("/{clientId}/establishments/{id}")
    @Operation(summary = "Consulta um estabelecimento (inclui INATIVOS)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estabelecimento encontrado"),
            @ApiResponse(responseCode = "404", description = "Cliente ou estabelecimento não encontrado",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    })
    public EstablishmentResponse findById(@PathVariable("clientId") UUID clientId, @PathVariable("id") UUID id) {
        return service.findById(clientId, id);
    }

    @PutMapping("/{clientId}/establishments/{id}")
    @Operation(summary = "Atualiza um estabelecimento ATIVO",
            description = "Se o produto mudar, o período do plano anterior é encerrado e um novo é aberto no histórico.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estabelecimento atualizado"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Estabelecimento não encontrado",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Estabelecimento inativo",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    })
    public EstablishmentResponse update(
            @PathVariable("clientId") UUID clientId,
            @PathVariable("id") UUID id,
            @RequestBody @Valid EstablishmentRequest request) {
        return service.update(clientId, id, request);
    }

    @DeleteMapping("/{clientId}/establishments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclusão lógica: marca o estabelecimento como INATIVO e encerra o plano atual no histórico")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Estabelecimento inativado"),
            @ApiResponse(responseCode = "404", description = "Estabelecimento não encontrado",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    })
    public void inactivate(@PathVariable("clientId") UUID clientId, @PathVariable("id") UUID id) {
        service.inactivate(clientId, id);
    }

    @GetMapping("/{clientId}/establishments/{id}/plan-history")
    @Operation(summary = "Histórico de planos do estabelecimento, do mais recente para o mais antigo")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Períodos em que cada produto foi usado"),
            @ApiResponse(responseCode = "404", description = "Estabelecimento não encontrado",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    })
    public List<PlanHistoryResponse> planHistory(@PathVariable("clientId") UUID clientId, @PathVariable("id") UUID id) {
        return service.planHistory(clientId, id);
    }

    @GetMapping("/establishments/by-product")
    @Operation(summary = "Quantos estabelecimentos ATIVOS usam cada produto (de todos os clientes)",
            description = "Usado pelo painel no Dashboard e no aviso ao inativar um produto.")
    @ApiResponse(responseCode = "200", description = "Um item por produto em uso")
    public List<ProductUsageResponse> activeUsageByProduct() {
        return service.activeUsageByProduct();
    }
}
