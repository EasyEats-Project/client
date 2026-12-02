package com.easyeats.client.repository;

import com.easyeats.client.model.EstablishmentPlanHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EstablishmentPlanHistoryRepository extends JpaRepository<EstablishmentPlanHistory, UUID> {

    /** Do período mais recente para o mais antigo. */
    List<EstablishmentPlanHistory> findByEstablishmentIdOrderByDataInicioDesc(UUID establishmentId);

    /** O período em aberto (plano atual), se houver. */
    Optional<EstablishmentPlanHistory> findByEstablishmentIdAndDataFimIsNull(UUID establishmentId);
}
