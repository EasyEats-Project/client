package com.easyeats.client.service;

import com.easyeats.client.dto.EstablishmentRequest;
import com.easyeats.client.dto.EstablishmentResponse;
import com.easyeats.client.dto.PlanHistoryResponse;
import com.easyeats.client.dto.ProductUsageResponse;
import com.easyeats.client.exception.ClientNotFoundException;
import com.easyeats.client.exception.EstablishmentNotFoundException;
import com.easyeats.client.exception.InactiveEntityException;
import com.easyeats.client.model.Client;
import com.easyeats.client.model.ClientStatus;
import com.easyeats.client.model.Establishment;
import com.easyeats.client.model.EstablishmentPlanHistory;
import com.easyeats.client.model.EstablishmentStatus;
import com.easyeats.client.repository.ClientRepository;
import com.easyeats.client.repository.EstablishmentPlanHistoryRepository;
import com.easyeats.client.repository.EstablishmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Regras dos estabelecimentos de um cliente.
 *
 * <ul>
 *   <li>Um cliente tem vários estabelecimentos; cada um usa um produto por vez.</li>
 *   <li>O produto pertence ao serviço product: aqui só guardamos o identificador dele.</li>
 *   <li>Todo produto usado por um estabelecimento fica no histórico de planos: o período
 *       atual tem {@code dataFim} nula e é fechado ao trocar de produto ou ao inativar.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class EstablishmentService {

    private final EstablishmentRepository repository;
    private final EstablishmentPlanHistoryRepository historyRepository;
    private final ClientRepository clientRepository;

    @Transactional
    public EstablishmentResponse create(UUID clientId, EstablishmentRequest request) {
        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> new ClientNotFoundException(clientId));
        if (client.getStatus() != ClientStatus.ATIVO) {
            throw new InactiveEntityException("Cliente inativo: não é possível cadastrar estabelecimentos");
        }

        Establishment establishment = new Establishment();
        establishment.setClientId(clientId);
        establishment.setStatus(EstablishmentStatus.ATIVO);
        apply(establishment, request);
        Establishment saved = repository.saveAndFlush(establishment);

        // O primeiro período do histórico começa no cadastro.
        historyRepository.save(EstablishmentPlanHistory.open(saved.getId(), saved.getProdutoId(), saved.getDataCadastro()));
        return EstablishmentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<EstablishmentResponse> list(UUID clientId, EstablishmentStatus status) {
        if (!clientRepository.existsById(clientId)) {
            throw new ClientNotFoundException(clientId);
        }
        List<Establishment> items = status == null
                ? repository.findByClientIdOrderByNomeAscIdAsc(clientId)
                : repository.findByClientIdAndStatusOrderByNomeAscIdAsc(clientId, status);
        return items.stream().map(EstablishmentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public EstablishmentResponse findById(UUID clientId, UUID id) {
        return EstablishmentResponse.from(getOrThrow(clientId, id));
    }

    @Transactional
    public EstablishmentResponse update(UUID clientId, UUID id, EstablishmentRequest request) {
        Establishment establishment = getOrThrow(clientId, id);
        if (establishment.getStatus() != EstablishmentStatus.ATIVO) {
            throw new InactiveEntityException("Estabelecimento inativo: não pode ser alterado");
        }

        boolean productChanged = !Objects.equals(establishment.getProdutoId(), request.produtoId());
        apply(establishment, request);

        if (productChanged) {
            Instant now = Instant.now();
            closeOpenPeriod(establishment.getId(), now);
            historyRepository.save(EstablishmentPlanHistory.open(establishment.getId(), request.produtoId(), now));
        }
        return EstablishmentResponse.from(repository.saveAndFlush(establishment));
    }

    /** Exclusão lógica: marca como INATIVO e encerra o período do plano atual. Idempotente. */
    @Transactional
    public void inactivate(UUID clientId, UUID id) {
        inactivate(getOrThrow(clientId, id));
    }

    /** Usado ao inativar um cliente: inativa todos os estabelecimentos ativos dele. */
    @Transactional
    public void inactivateAllOfClient(UUID clientId) {
        repository.findByClientIdAndStatus(clientId, EstablishmentStatus.ATIVO).forEach(this::inactivate);
    }

    @Transactional(readOnly = true)
    public List<PlanHistoryResponse> planHistory(UUID clientId, UUID id) {
        getOrThrow(clientId, id);
        return historyRepository.findByEstablishmentIdOrderByDataInicioDesc(id).stream()
                .map(PlanHistoryResponse::from)
                .toList();
    }

    /** Estabelecimentos ATIVOS por produto, de todos os clientes. */
    @Transactional(readOnly = true)
    public List<ProductUsageResponse> activeUsageByProduct() {
        return repository.countByProduct(EstablishmentStatus.ATIVO);
    }

    private void inactivate(Establishment establishment) {
        if (establishment.getStatus() == EstablishmentStatus.INATIVO) {
            return;
        }
        establishment.setStatus(EstablishmentStatus.INATIVO);
        closeOpenPeriod(establishment.getId(), Instant.now());
        repository.save(establishment);
    }

    /** Fecha o período em aberto e grava na hora, antes de qualquer novo período ser inserido. */
    private void closeOpenPeriod(UUID establishmentId, Instant end) {
        historyRepository.findByEstablishmentIdAndDataFimIsNull(establishmentId).ifPresent(open -> {
            open.setDataFim(end);
            historyRepository.saveAndFlush(open);
        });
    }

    private Establishment getOrThrow(UUID clientId, UUID id) {
        return repository.findByIdAndClientId(id, clientId)
                .orElseThrow(() -> new EstablishmentNotFoundException(id));
    }

    private static void apply(Establishment target, EstablishmentRequest request) {
        target.setNome(request.nome().trim());
        target.setCidade(blankToNull(request.cidade()));
        String uf = blankToNull(request.uf());
        target.setUf(uf == null ? null : uf.toUpperCase(Locale.ROOT));
        target.setTelefone(blankToNull(request.telefone()));
        target.setProdutoId(request.produtoId());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
