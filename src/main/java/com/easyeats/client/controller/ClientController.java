package com.easyeats.client.controller;

import com.easyeats.client.dto.ClientRequest;
import com.easyeats.client.dto.ClientResponse;
import com.easyeats.client.dto.ClientUpdateRequest;
import com.easyeats.client.dto.PageResponse;
import com.easyeats.client.model.ClientStatus;
import com.easyeats.client.service.ClientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/client")
@RequiredArgsConstructor
@Tag(name = "Client", description = "Gerenciamento de clientes (empresas)")
public class ClientController {

    private static final int MAX_PAGE_SIZE = 100;
    private static final String PROBLEM_JSON = "application/problem+json";

    private final ClientService service;

    @PostMapping
    @Operation(summary = "Cadastra um cliente (sempre criado como ATIVO)",
            description = "Cria um cliente com status `ATIVO`. O CNPJ deve ser válido e único; "
                    + "a URL do recurso criado é devolvida no header `Location`.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cliente criado",
                    headers = @Header(name = "Location", description = "URL do cliente criado",
                            schema = @Schema(type = "string", format = "uri")),
                    content = @Content(schema = @Schema(implementation = ClientResponse.class))),
            @ApiResponse(responseCode = "400", description = "Dados inválidos",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "CNPJ já cadastrado",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<ClientResponse> create(@RequestBody @Valid ClientRequest request) {
        ClientResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "Lista clientes com paginação e filtros opcionais por status e nome",
            description = "Ordenação fixa por razão social e id. `size` é limitado a 100 e `page` começa em 0.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de clientes"),
            @ApiResponse(responseCode = "400", description = "Parâmetro inválido (ex.: status desconhecido)",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    })
    public PageResponse<ClientResponse> list(
            @Parameter(description = "Filtra pelo status do cliente")
            @RequestParam(name = "status", required = false) ClientStatus status,
            @Parameter(description = "Filtra por nome (razão social ou nome fantasia)", example = "Acme")
            @RequestParam(name = "nome", required = false) String nome,
            @Parameter(description = "Número da página, iniciando em 0", example = "0")
            @RequestParam(name = "page", defaultValue = "0") int page,
            @Parameter(description = "Itens por página (1 a 100)", example = "20")
            @RequestParam(name = "size", defaultValue = "20") int size) {
        PageRequest pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by("razaoSocial", "id"));
        return service.list(status, nome, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta um cliente pelo identificador (inclui clientes INATIVOS)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cliente encontrado"),
            @ApiResponse(responseCode = "400", description = "Identificador inválido",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Cliente não encontrado",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ClientResponse findById(
            @Parameter(description = "Identificador do cliente (UUID)", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
            @PathVariable("id") UUID id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza os dados editáveis do cliente (o CNPJ não é alterável)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cliente atualizado"),
            @ApiResponse(responseCode = "400", description = "Dados ou identificador inválidos",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Cliente não encontrado",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ClientResponse update(
            @Parameter(description = "Identificador do cliente (UUID)", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
            @PathVariable("id") UUID id,
            @RequestBody @Valid ClientUpdateRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclusão lógica: marca o cliente como INATIVO")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Cliente inativado"),
            @ApiResponse(responseCode = "400", description = "Identificador inválido",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Cliente não encontrado",
                    content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    })
    public void inactivate(
            @Parameter(description = "Identificador do cliente (UUID)", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
            @PathVariable("id") UUID id) {
        service.inactivate(id);
    }
}
