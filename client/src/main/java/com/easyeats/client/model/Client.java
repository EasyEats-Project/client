package com.easyeats.client.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "client")
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "razao_social", nullable = false, length = 150)
    private String razaoSocial;

    @Column(name = "nome_fantasia", length = 150)
    private String nomeFantasia;

    /** Sempre normalizado: sem máscara e em maiúsculas (aceita CNPJ numérico e alfanumérico). */
    @Column(nullable = false, length = 14, updatable = false)
    private String cnpj;

    @Column(nullable = false, length = 150)
    private String email;

    @Column(length = 20)
    private String telefone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ClientStatus status;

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
