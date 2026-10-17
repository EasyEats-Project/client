package com.easyeats.client.controller;

import com.easyeats.client.dto.ClientRequest;
import com.easyeats.client.dto.ClientResponse;
import com.easyeats.client.dto.ClientUpdateRequest;
import com.easyeats.client.dto.PageResponse;
import com.easyeats.client.model.ClientStatus;
import com.easyeats.client.service.ClientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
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

    private final ClientService service;

    @PostMapping
    @Operation(summary = "Cadastra um cliente (sempre criado como ATIVO)")
    public ResponseEntity<ClientResponse> create(@RequestBody @Valid ClientRequest request) {
        ClientResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "Lista clientes com paginação e filtros opcionais por status e nome")
    public PageResponse<ClientResponse> list(
            @RequestParam(name = "status", required = false) ClientStatus status,
            @RequestParam(name = "nome", required = false) String nome,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        PageRequest pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by("razaoSocial", "id"));
        return service.list(status, nome, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta um cliente pelo identificador (inclui clientes INATIVOS)")
    public ClientResponse findById(@PathVariable("id") UUID id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza os dados editáveis do cliente (o CNPJ não é alterável)")
    public ClientResponse update(@PathVariable("id") UUID id, @RequestBody @Valid ClientUpdateRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclusão lógica: marca o cliente como INATIVO")
    public void inactivate(@PathVariable("id") UUID id) {
        service.inactivate(id);
    }
}
