package com.easyeats.client.service;

import com.easyeats.client.dto.ClientRequest;
import com.easyeats.client.dto.ClientResponse;
import com.easyeats.client.dto.ClientUpdateRequest;
import com.easyeats.client.dto.PageResponse;
import com.easyeats.client.exception.ClientNotFoundException;
import com.easyeats.client.exception.DuplicateCnpjException;
import com.easyeats.client.model.Client;
import com.easyeats.client.model.ClientStatus;
import com.easyeats.client.repository.ClientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientServiceTest {

    @Mock
    private ClientRepository repository;
    @Mock
    private EstablishmentService establishmentService;

    @InjectMocks
    private ClientService service;

    private static Client client(ClientStatus status) {
        Client c = new Client();
        c.setId(UUID.randomUUID());
        c.setRazaoSocial("Acme Alimentos LTDA");
        c.setNomeFantasia("Acme");
        c.setCnpj("11222333000181");
        c.setEmail("contato@acme.com.br");
        c.setTelefone("4836220000");
        c.setStatus(status);
        return c;
    }

    @Test
    void criaClienteAtivoComCnpjNormalizadoEEmailEmMinusculas() {
        ClientRequest request = new ClientRequest(
                "  Acme Alimentos LTDA ", " ", "11.222.333/0001-81", "  Contato@Acme.com.br ", "");
        when(repository.existsByCnpj("11222333000181")).thenReturn(false);
        when(repository.saveAndFlush(any(Client.class))).thenAnswer(inv -> inv.getArgument(0));

        ClientResponse response = service.create(request);

        ArgumentCaptor<Client> captor = ArgumentCaptor.forClass(Client.class);
        verify(repository).saveAndFlush(captor.capture());
        Client saved = captor.getValue();
        assertThat(saved.getCnpj()).isEqualTo("11222333000181");
        assertThat(saved.getStatus()).isEqualTo(ClientStatus.ATIVO);
        assertThat(saved.getRazaoSocial()).isEqualTo("Acme Alimentos LTDA");
        assertThat(saved.getNomeFantasia()).isNull();
        assertThat(saved.getTelefone()).isNull();
        assertThat(saved.getEmail()).isEqualTo("contato@acme.com.br");
        assertThat(response.status()).isEqualTo(ClientStatus.ATIVO);
    }

    @Test
    void naoCriaClienteComCnpjJaCadastrado() {
        ClientRequest request = new ClientRequest("Acme", null, "11.222.333/0001-81", "a@acme.com", null);
        when(repository.existsByCnpj("11222333000181")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request)).isInstanceOf(DuplicateCnpjException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void traduzViolacaoDeIntegridadeEmCnpjDuplicado() {
        ClientRequest request = new ClientRequest("Acme", null, "11222333000181", "a@acme.com", null);
        when(repository.existsByCnpj("11222333000181")).thenReturn(false);
        when(repository.saveAndFlush(any(Client.class))).thenThrow(new DataIntegrityViolationException("uk_client_cnpj"));

        assertThatThrownBy(() -> service.create(request)).isInstanceOf(DuplicateCnpjException.class);
    }

    @Test
    void consultaPorIdRetornaClienteInclusiveInativo() {
        Client inactive = client(ClientStatus.INATIVO);
        when(repository.findById(inactive.getId())).thenReturn(Optional.of(inactive));

        ClientResponse response = service.findById(inactive.getId());

        assertThat(response.id()).isEqualTo(inactive.getId());
        assertThat(response.status()).isEqualTo(ClientStatus.INATIVO);
    }

    @Test
    void consultaPorIdInexistenteLancaNaoEncontrado() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(id)).isInstanceOf(ClientNotFoundException.class);
    }

    @Test
    void atualizaApenasCamposEditaveisSemAlterarCnpjNemStatus() {
        Client existing = client(ClientStatus.ATIVO);
        when(repository.findById(existing.getId())).thenReturn(Optional.of(existing));
        ClientUpdateRequest request = new ClientUpdateRequest(
                "Acme Brasil LTDA", "Acme BR", "Novo@Acme.com.br", "48999990000");

        ClientResponse response = service.update(existing.getId(), request);

        assertThat(response.razaoSocial()).isEqualTo("Acme Brasil LTDA");
        assertThat(response.nomeFantasia()).isEqualTo("Acme BR");
        assertThat(response.email()).isEqualTo("novo@acme.com.br");
        assertThat(response.telefone()).isEqualTo("48999990000");
        assertThat(response.cnpj()).isEqualTo("11222333000181");
        assertThat(response.status()).isEqualTo(ClientStatus.ATIVO);
    }

    @Test
    void atualizacaoDeClienteInexistenteLancaNaoEncontrado() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(id, new ClientUpdateRequest("Acme", null, "a@acme.com", null)))
                .isInstanceOf(ClientNotFoundException.class);
    }

    @Test
    void exclusaoEhLogicaEMarcaClienteComoInativo() {
        Client existing = client(ClientStatus.ATIVO);
        when(repository.findById(existing.getId())).thenReturn(Optional.of(existing));

        service.inactivate(existing.getId());

        assertThat(existing.getStatus()).isEqualTo(ClientStatus.INATIVO);
        verify(repository, never()).delete(any(Client.class));
        verify(repository, never()).deleteById(any());
    }

    @Test
    void exclusaoEhIdempotenteParaClienteJaInativo() {
        Client existing = client(ClientStatus.INATIVO);
        when(repository.findById(existing.getId())).thenReturn(Optional.of(existing));

        service.inactivate(existing.getId());

        assertThat(existing.getStatus()).isEqualTo(ClientStatus.INATIVO);
    }

    @Test
    void exclusaoDeClienteInexistenteLancaNaoEncontrado() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.inactivate(id)).isInstanceOf(ClientNotFoundException.class);
    }

    @Test
    void listaClientesPaginadosMapeandoParaResposta() {
        Client existing = client(ClientStatus.ATIVO);
        PageRequest pageable = PageRequest.of(0, 20);
        Page<Client> page = new PageImpl<>(List.of(existing), pageable, 1);
        when(repository.findAll(ArgumentMatchers.<Specification<Client>>any(), ArgumentMatchers.eq(pageable)))
                .thenReturn(page);

        PageResponse<ClientResponse> response = service.list(ClientStatus.ATIVO, "acme", pageable);

        assertThat(response.content()).hasSize(1);
        assertThat(response.content().get(0).cnpj()).isEqualTo("11222333000181");
        assertThat(response.page()).isZero();
        assertThat(response.size()).isEqualTo(20);
        assertThat(response.totalElements()).isEqualTo(1);
        assertThat(response.totalPages()).isEqualTo(1);
    }

    @Test
    void inativarOClienteInativaTambemOsEstabelecimentosDele() {
        Client existing = client(ClientStatus.ATIVO);
        when(repository.findById(existing.getId())).thenReturn(Optional.of(existing));

        service.inactivate(existing.getId());

        assertThat(existing.getStatus()).isEqualTo(ClientStatus.INATIVO);
        verify(establishmentService).inactivateAllOfClient(existing.getId());
    }

    @Test
    void clienteInexistenteNaoDisparaACascata() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.inactivate(id)).isInstanceOf(ClientNotFoundException.class);

        verify(establishmentService, never()).inactivateAllOfClient(any());
    }}
