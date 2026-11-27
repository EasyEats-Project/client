package com.easyeats.client.controller;

import com.easyeats.client.dto.ClientResponse;
import com.easyeats.client.dto.PageResponse;
import com.easyeats.client.exception.ClientNotFoundException;
import com.easyeats.client.exception.DuplicateCnpjException;
import com.easyeats.client.exception.GlobalExceptionHandler;
import com.easyeats.client.model.ClientStatus;
import com.easyeats.client.service.ClientService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ClientControllerTest {

    private static final String VALID_CREATE = """
            {
              "razaoSocial": "Acme Alimentos LTDA",
              "nomeFantasia": "Acme",
              "cnpj": "11.222.333/0001-81",
              "email": "contato@acme.com.br",
              "telefone": "(48) 3622-0000"
            }
            """;

    @Mock
    private ClientService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ClientController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private static ClientResponse response(UUID id, ClientStatus status) {
        Instant now = Instant.parse("2026-10-14T12:00:00Z");
        return new ClientResponse(id, "Acme Alimentos LTDA", "Acme", "11222333000181",
                "contato@acme.com.br", "(48) 3622-0000", status, now, now);
    }

    @Test
    void postRetorna201ComLocationEClienteCriado() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.create(any())).thenReturn(response(id, ClientStatus.ATIVO));

        mockMvc.perform(post("/client").contentType(MediaType.APPLICATION_JSON).content(VALID_CREATE))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andExpect(jsonPath("$.cnpj").value("11222333000181"));
    }

    @Test
    void postComDadosInvalidosRetorna400ComErrosPorCampo() throws Exception {
        String invalid = """
                { "razaoSocial": "", "cnpj": "11.222.333/0001-82", "email": "nao-e-email" }
                """;

        mockMvc.perform(post("/client").contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.razaoSocial").exists())
                .andExpect(jsonPath("$.errors.cnpj").exists())
                .andExpect(jsonPath("$.errors.email").exists());

        verify(service, never()).create(any());
    }

    @Test
    void postComCnpjDuplicadoRetorna409() throws Exception {
        when(service.create(any())).thenThrow(new DuplicateCnpjException("11222333000181"));

        mockMvc.perform(post("/client").contentType(MediaType.APPLICATION_JSON).content(VALID_CREATE))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void getPorIdRetorna200() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.findById(id)).thenReturn(response(id, ClientStatus.INATIVO));

        mockMvc.perform(get("/client/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.status").value("INATIVO"));
    }

    @Test
    void getPorIdInexistenteRetorna404() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.findById(id)).thenThrow(new ClientNotFoundException(id));

        mockMvc.perform(get("/client/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getComIdQueNaoEUuidRetorna400() throws Exception {
        mockMvc.perform(get("/client/{id}", "abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getListaAplicaFiltrosELimitaTamanhoDaPagina() throws Exception {
        UUID id = UUID.randomUUID();
        PageResponse<ClientResponse> page = new PageResponse<>(
                List.of(response(id, ClientStatus.ATIVO)), 0, 100, 1, 1);
        when(service.list(eq(ClientStatus.ATIVO), eq("acme"), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/client")
                        .param("status", "ATIVO").param("nome", "acme")
                        .param("page", "-3").param("size", "500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id.toString()))
                .andExpect(jsonPath("$.totalElements").value(1));

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(service).list(eq(ClientStatus.ATIVO), eq("acme"), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isZero();
        assertThat(captor.getValue().getPageSize()).isEqualTo(100);
    }

    @Test
    void getListaComStatusInvalidoRetorna400() throws Exception {
        mockMvc.perform(get("/client").param("status", "QUALQUER"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void putAtualizaCliente() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.update(eq(id), any())).thenReturn(response(id, ClientStatus.ATIVO));
        String body = """
                { "razaoSocial": "Acme Brasil LTDA", "email": "novo@acme.com.br" }
                """;

        mockMvc.perform(put("/client/{id}", id).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));
    }

    @Test
    void putSemCamposObrigatoriosRetorna400() throws Exception {
        mockMvc.perform(put("/client/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.razaoSocial").exists())
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void deleteRetorna204() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/client/{id}", id))
                .andExpect(status().isNoContent());

        verify(service).inactivate(id);
    }

    @Test
    void deleteDeClienteInexistenteRetorna404() throws Exception {
        UUID id = UUID.randomUUID();
        org.mockito.Mockito.doThrow(new ClientNotFoundException(id)).when(service).inactivate(id);

        mockMvc.perform(delete("/client/{id}", id))
                .andExpect(status().isNotFound());
    }
}
