package com.easyeats.client.repository;

import com.easyeats.client.dto.ProductUsageResponse;
import com.easyeats.client.model.Establishment;
import com.easyeats.client.model.EstablishmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EstablishmentRepository extends JpaRepository<Establishment, UUID> {

    List<Establishment> findByClientIdOrderByNomeAscIdAsc(UUID clientId);

    List<Establishment> findByClientIdAndStatusOrderByNomeAscIdAsc(UUID clientId, EstablishmentStatus status);

    List<Establishment> findByClientIdAndStatus(UUID clientId, EstablishmentStatus status);

    Optional<Establishment> findByIdAndClientId(UUID id, UUID clientId);

    /** Quantos estabelecimentos com o status informado usam cada produto. */
    @Query("""
            select new com.easyeats.client.dto.ProductUsageResponse(e.produtoId, count(e))
            from Establishment e
            where e.status = :status
            group by e.produtoId
            order by e.produtoId
            """)
    List<ProductUsageResponse> countByProduct(@Param("status") EstablishmentStatus status);
}
