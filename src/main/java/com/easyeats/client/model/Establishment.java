package com.easyeats.client.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Estabelecimento de um cliente (ex.: uma das lojas da empresa), que usa um produto/plano.
 * O produto pertence ao serviço product; aqui guardamos só o identificador dele.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "establishment")
public class Establishment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "client_id", nullable = false, updatable = false)
    private UUID clientId;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(length = 100)
    private String cidade;

    /** Sigla do estado em maiúsculas (ex.: SC). */
    @Column(length = 2)
    private String uf;

    @Column(length = 20)
    private String telefone;

    /** Identificador do produto/plano no serviço product (sem chave estrangeira entre bancos). */
    @Column(name = "produto_id", nullable = false)
    private Long produtoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstablishmentStatus status;

    @Column(name = "data_cadastro", nullable = false, updatable = false)
    private Instant dataCadastro;

    @Column(name = "data_atualizacao", nullable = false)
    private Instant dataAtualizacao;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.dataCadastro = now;
        this.dataAtualizacao = now;
    }

    @PreUpdate
    void onUpdate() {
        this.dataAtualizacao = Instant.now();
    }
}
