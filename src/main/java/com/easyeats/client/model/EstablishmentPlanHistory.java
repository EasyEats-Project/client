package com.easyeats.client.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Um período em que um estabelecimento usou um produto/plano.
 * {@code dataFim} nula significa que é o período atual.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "establishment_plan_history")
public class EstablishmentPlanHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "establishment_id", nullable = false, updatable = false)
    private UUID establishmentId;

    @Column(name = "produto_id", nullable = false, updatable = false)
    private Long produtoId;

    @Column(name = "data_inicio", nullable = false, updatable = false)
    private Instant dataInicio;

    @Column(name = "data_fim")
    private Instant dataFim;

    public static EstablishmentPlanHistory open(UUID establishmentId, Long produtoId, Instant start) {
        EstablishmentPlanHistory entry = new EstablishmentPlanHistory();
        entry.setEstablishmentId(establishmentId);
        entry.setProdutoId(produtoId);
        entry.setDataInicio(start);
        return entry;
    }
}
