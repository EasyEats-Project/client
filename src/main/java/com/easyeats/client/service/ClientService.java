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
import com.easyeats.client.repository.ClientSpecifications;
import com.easyeats.client.validation.CnpjUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ClientService {

    private final ClientRepository repository;
    private final EstablishmentService establishmentService;

    @Transactional
    public ClientResponse create(ClientRequest request) {
        String cnpj = CnpjUtils.normalize(request.cnpj());
        if (repository.existsByCnpj(cnpj)) {
            throw new DuplicateCnpjException(cnpj);
        }

        Client client = new Client();
        client.setCnpj(cnpj);
        client.setRazaoSocial(request.razaoSocial().trim());
        client.setNomeFantasia(blankToNull(request.nomeFantasia()));
        client.setEmail(request.email().trim().toLowerCase(Locale.ROOT));
        client.setTelefone(blankToNull(request.telefone()));
        client.setStatus(ClientStatus.ATIVO);

        try {
            return ClientResponse.from(repository.saveAndFlush(client));
        } catch (DataIntegrityViolationException ex) {
            // Corrida entre duas requisições com o mesmo CNPJ: a constraint única do banco decide.
            throw new DuplicateCnpjException(cnpj);
        }
    }

    @Transactional(readOnly = true)
    public ClientResponse findById(UUID id) {
        return ClientResponse.from(getOrThrow(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<ClientResponse> list(ClientStatus status, String nome, Pageable pageable) {
        Page<Client> page = repository.findAll(ClientSpecifications.filter(status, nome), pageable);
        return PageResponse.from(page.map(ClientResponse::from));
    }

    @Transactional
    public ClientResponse update(UUID id, ClientUpdateRequest request) {
        Client client = getOrThrow(id);
        client.setRazaoSocial(request.razaoSocial().trim());
        client.setNomeFantasia(blankToNull(request.nomeFantasia()));
        client.setEmail(request.email().trim().toLowerCase(Locale.ROOT));
        client.setTelefone(blankToNull(request.telefone()));
        // Entidade gerenciada: o commit grava as alterações e o @PreUpdate atualiza dataAtualizacao.
        return ClientResponse.from(client);
    }

    /** Exclusão lógica: o registro é mantido com status INATIVO. Operação idempotente. */
    @Transactional
    public void inactivate(UUID id) {
        Client client = getOrThrow(id);
        if (client.getStatus() != ClientStatus.INATIVO) {
            client.setStatus(ClientStatus.INATIVO);
        }
        // Inativar o cliente inativa tambem os estabelecimentos dele (e encerra os planos em uso).
        establishmentService.inactivateAllOfClient(id);
    }

    private Client getOrThrow(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ClientNotFoundException(id));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
