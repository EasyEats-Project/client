package com.easyeats.client.controller;

import com.easyeats.client.dto.EstablishmentResponse;
import com.easyeats.client.dto.PlanHistoryResponse;
import com.easyeats.client.dto.ProductUsageResponse;
import com.easyeats.client.exception.ClientNotFoundException;
import com.easyeats.client.exception.EstablishmentNotFoundException;
import com.easyeats.client.exception.GlobalExceptionHandler;
import com.easyeats.client.exception.InactiveEntityException;
import com.easyeats.client.model.EstablishmentStatus;
import com.easyeats.client.service.EstablishmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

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
class EstablishmentControllerTest {

    private static final String VALID = """
            { "nome": "Pizzaria Acme - Centro", "cidade": "Florianópolis", "uf": "SC",
              "telefone": "(48) 3622-0000", "produtoId": 7 }
            """;

    @Mock
    private EstablishmentService service;

    private MockMvc mockMvc;
    private final UUID clientId = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new EstablishmentController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private EstablishmentResponse response() {
        Instant now = Instant.parse("2026-10-14T12:00:00Z");
        return new EstablishmentResponse(id, clientId, "Pizzaria Acme - Centro", "Florianópolis", "SC",
                "(48) 3622-0000", 7L, EstablishmentStatus.ATIVO, now, now);
    }

    @Test
    void postRetorna201ComLocation() throws Exception {
        when(service.create(eq(clientId), any())).thenReturn(response());

        mockMvc.perform(post("/client/{c}/establishments", clientId).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.produtoId").value(7))
                .andExpect(jsonPath("$.status").value("ATIVO"));
    }

    @Test
    void postInvalidoRetorna400ComErrosPorCampoENaoChamaOServico() throws Exception {
        String invalid = """
                { "nome": "", "uf": "SCX", "telefone": "abc", "produtoId": 0 }
                """;

        mockMvc.perform(post("/client/{c}/establishments", clientId).contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.nome").exists())
                .andExpect(jsonPath("$.errors.uf").exists())
                .andExpect(jsonPath("$.errors.telefone").exists())
                .andExpect(jsonPath("$.errors.produtoId").exists());
        verify(service, never()).create(any(), any());
    }

    @Test
    void postSemProdutoRetorna400() throws Exception {
        mockMvc.perform(post("/client/{c}/establishments", clientId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Loja\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.produtoId").value("Produto é obrigatório"));
    }

    @Test
    void postParaClienteInexistenteRetorna404EInativoRetorna409() throws Exception {
        when(service.create(eq(clientId), any())).thenThrow(new ClientNotFoundException(clientId));
        mockMvc.perform(post("/client/{c}/establishments", clientId).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isNotFound());

        when(service.create(eq(clientId), any())).thenThrow(new InactiveEntityException("Cliente inativo"));
        mockMvc.perform(post("/client/{c}/establishments", clientId).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Cliente inativo"));
    }

    @Test
    void getListaComFiltroDeStatus() throws Exception {
        when(service.list(clientId, EstablishmentStatus.ATIVO)).thenReturn(List.of(response()));

        mockMvc.perform(get("/client/{c}/establishments", clientId).param("status", "ATIVO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nome").value("Pizzaria Acme - Centro"));
    }

    @Test
    void getComStatusInvalidoRetorna400() throws Exception {
        mockMvc.perform(get("/client/{c}/establishments", clientId).param("status", "XYZ"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getPorIdEPutRetornamOEstabelecimento() throws Exception {
        when(service.findById(clientId, id)).thenReturn(response());
        when(service.update(eq(clientId), eq(id), any())).thenReturn(response());

        mockMvc.perform(get("/client/{c}/establishments/{id}", clientId, id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientId").value(clientId.toString()));
        mockMvc.perform(put("/client/{c}/establishments/{id}", clientId, id).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isOk());
    }

    @Test
    void estabelecimentoInexistenteRetorna404() throws Exception {
        when(service.findById(clientId, id)).thenThrow(new EstablishmentNotFoundException(id));

        mockMvc.perform(get("/client/{c}/establishments/{id}", clientId, id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Estabelecimento não encontrado"));
    }

    @Test
    void putEmInativoRetorna409() throws Exception {
        when(service.update(eq(clientId), eq(id), any())).thenThrow(new InactiveEntityException("inativo"));

        mockMvc.perform(put("/client/{c}/establishments/{id}", clientId, id).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isConflict());
    }

    @Test
    void deleteRetorna204() throws Exception {
        mockMvc.perform(delete("/client/{c}/establishments/{id}", clientId, id)).andExpect(status().isNoContent());
        verify(service).inactivate(clientId, id);
    }

    @Test
    void historicoEUsoPorProduto() throws Exception {
        Instant inicio = Instant.parse("2026-01-01T00:00:00Z");
        when(service.planHistory(clientId, id)).thenReturn(List.of(new PlanHistoryResponse(9L, inicio, null)));
        when(service.activeUsageByProduct()).thenReturn(List.of(new ProductUsageResponse(9L, 3L)));

        mockMvc.perform(get("/client/{c}/establishments/{id}/plan-history", clientId, id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].produtoId").value(9))
                .andExpect(jsonPath("$[0].dataFim").doesNotExist());
        mockMvc.perform(get("/client/establishments/by-product"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].produtoId").value(9))
                .andExpect(jsonPath("$[0].total").value(3));
    }
}
