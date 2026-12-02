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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EstablishmentServiceTest {

    @Mock
    private EstablishmentRepository repository;
    @Mock
    private EstablishmentPlanHistoryRepository historyRepository;
    @Mock
    private ClientRepository clientRepository;
    @InjectMocks
    private EstablishmentService service;

    private final UUID clientId = UUID.randomUUID();

    private Client client(ClientStatus status) {
        Client c = new Client();
        c.setId(clientId);
        c.setStatus(status);
        return c;
    }

    private Establishment establishment(EstablishmentStatus status, long produtoId) {
        Establishment e = new Establishment();
        e.setId(UUID.randomUUID());
        e.setClientId(clientId);
        e.setNome("Loja Centro");
        e.setProdutoId(produtoId);
        e.setStatus(status);
        e.setDataCadastro(Instant.parse("2026-01-01T10:00:00Z"));
        return e;
    }

    private static EstablishmentRequest request(long produtoId) {
        return new EstablishmentRequest("  Loja Centro ", " ", "sc", "", produtoId);
    }

    @Test
    void criaAtivoNormalizaCamposEAbreOHistoricoComOPlano() {
        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client(ClientStatus.ATIVO)));
        when(repository.saveAndFlush(any(Establishment.class))).thenAnswer(inv -> {
            Establishment e = inv.getArgument(0);
            e.setId(UUID.randomUUID());
            e.setDataCadastro(Instant.parse("2026-02-01T10:00:00Z"));
            return e;
        });

        EstablishmentResponse response = service.create(clientId, request(7));

        ArgumentCaptor<Establishment> saved = ArgumentCaptor.forClass(Establishment.class);
        verify(repository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(EstablishmentStatus.ATIVO);
        assertThat(saved.getValue().getClientId()).isEqualTo(clientId);
        assertThat(saved.getValue().getNome()).isEqualTo("Loja Centro");
        assertThat(saved.getValue().getCidade()).isNull();
        assertThat(saved.getValue().getUf()).isEqualTo("SC");
        assertThat(saved.getValue().getTelefone()).isNull();

        ArgumentCaptor<EstablishmentPlanHistory> history = ArgumentCaptor.forClass(EstablishmentPlanHistory.class);
        verify(historyRepository).save(history.capture());
        assertThat(history.getValue().getProdutoId()).isEqualTo(7L);
        assertThat(history.getValue().getDataFim()).isNull();
        assertThat(history.getValue().getDataInicio()).isEqualTo(Instant.parse("2026-02-01T10:00:00Z"));
        assertThat(response.produtoId()).isEqualTo(7L);
    }

    @Test
    void naoCriaParaClienteInexistenteOuInativo() {
        when(clientRepository.findById(clientId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(clientId, request(7))).isInstanceOf(ClientNotFoundException.class);

        when(clientRepository.findById(clientId)).thenReturn(Optional.of(client(ClientStatus.INATIVO)));
        assertThatThrownBy(() -> service.create(clientId, request(7))).isInstanceOf(InactiveEntityException.class);

        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void trocarOProdutoFechaOPeriodoAtualANTESDeAbrirOProximo() {
        Establishment e = establishment(EstablishmentStatus.ATIVO, 7);
        EstablishmentPlanHistory open = EstablishmentPlanHistory.open(e.getId(), 7L, e.getDataCadastro());
        when(repository.findByIdAndClientId(e.getId(), clientId)).thenReturn(Optional.of(e));
        when(historyRepository.findByEstablishmentIdAndDataFimIsNull(e.getId())).thenReturn(Optional.of(open));
        when(repository.saveAndFlush(e)).thenReturn(e);

        EstablishmentResponse response = service.update(clientId, e.getId(), request(9));

        assertThat(response.produtoId()).isEqualTo(9L);
        assertThat(open.getDataFim()).isNotNull();
        // A ordem importa: o índice único permite só um período aberto por estabelecimento.
        InOrder order = inOrder(historyRepository);
        order.verify(historyRepository).saveAndFlush(open);
        ArgumentCaptor<EstablishmentPlanHistory> next = ArgumentCaptor.forClass(EstablishmentPlanHistory.class);
        order.verify(historyRepository).save(next.capture());
        assertThat(next.getValue().getProdutoId()).isEqualTo(9L);
        assertThat(next.getValue().getDataFim()).isNull();
        assertThat(next.getValue().getDataInicio()).isEqualTo(open.getDataFim());
    }

    @Test
    void editarSemTrocarOProdutoNaoMexeNoHistorico() {
        Establishment e = establishment(EstablishmentStatus.ATIVO, 7);
        when(repository.findByIdAndClientId(e.getId(), clientId)).thenReturn(Optional.of(e));
        when(repository.saveAndFlush(e)).thenReturn(e);

        service.update(clientId, e.getId(), new EstablishmentRequest("Novo nome", null, null, null, 7L));

        assertThat(e.getNome()).isEqualTo("Novo nome");
        verify(historyRepository, never()).save(any());
        verify(historyRepository, never()).saveAndFlush(any());
    }

    @Test
    void naoEditaEstabelecimentoInativoNemDeOutroCliente() {
        Establishment inativo = establishment(EstablishmentStatus.INATIVO, 7);
        when(repository.findByIdAndClientId(inativo.getId(), clientId)).thenReturn(Optional.of(inativo));
        assertThatThrownBy(() -> service.update(clientId, inativo.getId(), request(9)))
                .isInstanceOf(InactiveEntityException.class);

        UUID outro = UUID.randomUUID();
        when(repository.findByIdAndClientId(outro, clientId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.update(clientId, outro, request(9)))
                .isInstanceOf(EstablishmentNotFoundException.class);
    }

    @Test
    void inativarMarcaInativoEEncerraOPeriodoDoPlano() {
        Establishment e = establishment(EstablishmentStatus.ATIVO, 7);
        EstablishmentPlanHistory open = EstablishmentPlanHistory.open(e.getId(), 7L, e.getDataCadastro());
        when(repository.findByIdAndClientId(e.getId(), clientId)).thenReturn(Optional.of(e));
        when(historyRepository.findByEstablishmentIdAndDataFimIsNull(e.getId())).thenReturn(Optional.of(open));

        service.inactivate(clientId, e.getId());

        assertThat(e.getStatus()).isEqualTo(EstablishmentStatus.INATIVO);
        assertThat(open.getDataFim()).isNotNull();
        verify(repository).save(e);
    }

    @Test
    void inativarDeNovoNaoFazNada() {
        Establishment e = establishment(EstablishmentStatus.INATIVO, 7);
        when(repository.findByIdAndClientId(e.getId(), clientId)).thenReturn(Optional.of(e));

        service.inactivate(clientId, e.getId());

        verify(repository, never()).save(any());
        verify(historyRepository, never()).saveAndFlush(any());
    }

    @Test
    void inativarOClienteInativaSoOsEstabelecimentosAtivos() {
        Establishment a = establishment(EstablishmentStatus.ATIVO, 7);
        Establishment b = establishment(EstablishmentStatus.ATIVO, 8);
        when(repository.findByClientIdAndStatus(clientId, EstablishmentStatus.ATIVO)).thenReturn(List.of(a, b));

        service.inactivateAllOfClient(clientId);

        assertThat(a.getStatus()).isEqualTo(EstablishmentStatus.INATIVO);
        assertThat(b.getStatus()).isEqualTo(EstablishmentStatus.INATIVO);
        verify(repository).save(a);
        verify(repository).save(b);
    }

    @Test
    void listaFiltraPorStatusEExigeClienteExistente() {
        when(clientRepository.existsById(clientId)).thenReturn(true);
        Establishment e = establishment(EstablishmentStatus.ATIVO, 7);
        when(repository.findByClientIdOrderByNomeAscIdAsc(clientId)).thenReturn(List.of(e));
        when(repository.findByClientIdAndStatusOrderByNomeAscIdAsc(clientId, EstablishmentStatus.INATIVO)).thenReturn(List.of());

        assertThat(service.list(clientId, null)).hasSize(1);
        assertThat(service.list(clientId, EstablishmentStatus.INATIVO)).isEmpty();

        UUID desconhecido = UUID.randomUUID();
        when(clientRepository.existsById(desconhecido)).thenReturn(false);
        assertThatThrownBy(() -> service.list(desconhecido, null)).isInstanceOf(ClientNotFoundException.class);
    }

    @Test
    void historicoDevolveOsPeriodosEUsoPorProdutoVemDoRepositorio() {
        Establishment e = establishment(EstablishmentStatus.ATIVO, 9);
        EstablishmentPlanHistory atual = EstablishmentPlanHistory.open(e.getId(), 9L, Instant.parse("2026-03-01T00:00:00Z"));
        EstablishmentPlanHistory antigo = EstablishmentPlanHistory.open(e.getId(), 7L, Instant.parse("2026-01-01T00:00:00Z"));
        antigo.setDataFim(Instant.parse("2026-03-01T00:00:00Z"));
        when(repository.findByIdAndClientId(e.getId(), clientId)).thenReturn(Optional.of(e));
        when(historyRepository.findByEstablishmentIdOrderByDataInicioDesc(e.getId())).thenReturn(List.of(atual, antigo));
        when(repository.countByProduct(EstablishmentStatus.ATIVO)).thenReturn(List.of(new ProductUsageResponse(9L, 2L)));

        List<PlanHistoryResponse> history = service.planHistory(clientId, e.getId());

        assertThat(history).extracting(PlanHistoryResponse::produtoId).containsExactly(9L, 7L);
        assertThat(history.get(0).dataFim()).isNull();
        assertThat(service.activeUsageByProduct()).containsExactly(new ProductUsageResponse(9L, 2L));
    }
}
