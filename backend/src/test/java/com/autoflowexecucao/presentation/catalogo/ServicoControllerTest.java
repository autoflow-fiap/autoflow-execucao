package com.autoflowexecucao.presentation.catalogo;

import com.autoflowexecucao.application.service.CatalogoService;
import com.autoflowexecucao.application.service.CatalogoService.Pagina;
import com.autoflowexecucao.domain.MetricaServico;
import com.autoflowexecucao.domain.Servico;
import com.autoflowexecucao.presentation.ApiExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ServicoControllerTest {
    private CatalogoService catalogo;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        catalogo = mock(CatalogoService.class);
        mvc = MockMvcBuilders.standaloneSetup(new ServicoController(catalogo))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void criaServicoERetornaCreated() throws Exception {
        Servico servico = servico(1L, "Troca de oleo");
        when(catalogo.criarServico("Troca de oleo", "Completa", new BigDecimal("150.00")))
                .thenReturn(servico);

        mvc.perform(post("/servicos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Troca de oleo","descricao":"Completa","valor":150.00}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nome").value("Troca de oleo"));
    }

    @Test
    void buscaEListaServicosComPaginacaoPadraoEInformada() throws Exception {
        when(catalogo.buscarServico(1L)).thenReturn(servico(1L, "Servico"));
        Pagina<Servico> pagina = new Pagina<>(List.of(servico(2L, "Outro")), 2, 5, 11, 3);
        when(catalogo.listarServicos(2, 5)).thenReturn(pagina);
        when(catalogo.listarServicos(0, 20)).thenReturn(new Pagina<>(List.of(), 0, 20, 0, 0));

        mvc.perform(get("/servicos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
        mvc.perform(get("/servicos"))
                .andExpect(status().isOk());
        mvc.perform(get("/servicos").param("page", "2").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(11))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.content[0].id").value(2));

        verify(catalogo).listarServicos(0, 20);
        verify(catalogo).listarServicos(2, 5);
    }

    @Test
    void atualizaServicoEInativaComNoContent() throws Exception {
        Servico atualizado = servico(1L, "Novo nome");
        when(catalogo.atualizarServico(1L, "Novo nome", null, new BigDecimal("175.00")))
                .thenReturn(atualizado);

        mvc.perform(patch("/servicos/1/atualizacao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Novo nome","valor":175.00}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Novo nome"));

        mvc.perform(delete("/servicos/1"))
                .andExpect(status().isNoContent());

        verify(catalogo).inativarServico(1L);
    }

    @Test
    void calculaTemposMediosDasMetricasESuportaZeroExecucoes() throws Exception {
        MetricaServico comExecucoes = metrica(1L, "Troca", 2, 750);
        MetricaServico semExecucoes = metrica(2L, "Inspecao", 0, 0);
        when(catalogo.metricas()).thenReturn(List.of(comExecucoes, semExecucoes));

        mvc.perform(get("/servicos/metricas/tempo-medio"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tempoMedioSegundos").value(375.0))
                .andExpect(jsonPath("$[0].tempoMedioMinutos").value(6.25))
                .andExpect(jsonPath("$[0].tempoMedioHoras").value(0.10416666666666667))
                .andExpect(jsonPath("$[1].tempoMedioSegundos").value(0.0))
                .andExpect(jsonPath("$[1].tempoMedioMinutos").value(0.0));
    }

    @Test
    void rejeitaCriacaoEAtualizacaoInvalidas() throws Exception {
        mvc.perform(post("/servicos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":" ","valor":-1}
                                """))
                .andExpect(status().isBadRequest());

        mvc.perform(patch("/servicos/1/atualizacao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"valor":-0.01}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(catalogo);
    }

    private static Servico servico(Long id, String nome) {
        var servico = new Servico();
        servico.id = id;
        servico.nome = nome;
        servico.valor = BigDecimal.ZERO;
        return servico;
    }

    private static MetricaServico metrica(Long id, String nome, long quantidade, long somaSegundos) {
        var metrica = new MetricaServico();
        metrica.servicoId = id;
        metrica.nomeServico = nome;
        metrica.quantidadeExecucoes = quantidade;
        metrica.somaSegundos = somaSegundos;
        return metrica;
    }
}
