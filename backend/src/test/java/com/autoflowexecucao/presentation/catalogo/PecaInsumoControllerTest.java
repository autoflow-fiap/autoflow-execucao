package com.autoflowexecucao.presentation.catalogo;

import com.autoflowexecucao.application.service.CatalogoService;
import com.autoflowexecucao.application.service.CatalogoService.Pagina;
import com.autoflowexecucao.domain.PecaInsumo;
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

class PecaInsumoControllerTest {
    private CatalogoService catalogo;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        catalogo = mock(CatalogoService.class);
        mvc = MockMvcBuilders.standaloneSetup(new PecaInsumoController(catalogo))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void criaPecaERetornaCreated() throws Exception {
        PecaInsumo peca = peca(1L, "Filtro");
        when(catalogo.criarPeca("Filtro", new BigDecimal("30.00"), 5, PecaInsumo.Tipo.PECA))
                .thenReturn(peca);

        mvc.perform(post("/peca-insumo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Filtro","valor":30.00,"quantidade":5,"tipo":"PECA"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.tipo").value("PECA"));
    }

    @Test
    void buscaEListaPecasComFiltrosEPaginacao() throws Exception {
        PecaInsumo peca = peca(1L, "Filtro");
        when(catalogo.buscarPeca(1L)).thenReturn(peca);
        when(catalogo.listarPecas(null, null, 0, 10))
                .thenReturn(new Pagina<>(List.of(peca), 0, 10, 1, 1));
        when(catalogo.listarPecas("oleo", PecaInsumo.Tipo.INSUMO, 1, 5))
                .thenReturn(new Pagina<>(List.of(), 1, 5, 0, 0));

        mvc.perform(get("/peca-insumo/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Filtro"));
        mvc.perform(get("/peca-insumo"))
                .andExpect(status().isOk());
        mvc.perform(get("/peca-insumo")
                        .param("nome", "oleo")
                        .param("tipo", "INSUMO")
                        .param("page", "1")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(5));

        verify(catalogo).listarPecas(null, null, 0, 10);
        verify(catalogo).listarPecas("oleo", PecaInsumo.Tipo.INSUMO, 1, 5);
    }

    @Test
    void atualizaPecaPreservandoCamposOpcionaisNoMapeamento() throws Exception {
        PecaInsumo peca = peca(1L, "Filtro novo");
        when(catalogo.atualizarPeca(1L, "Filtro novo", null, 8, PecaInsumo.Tipo.INSUMO))
                .thenReturn(peca);

        mvc.perform(patch("/peca-insumo/1/atualizacao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Filtro novo","quantidade":8,"tipo":"INSUMO"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Filtro novo"));
    }

    @Test
    void ajustaEstoqueERemovePeca() throws Exception {
        PecaInsumo peca = peca(1L, "Filtro");
        peca.quantidade = 7;
        when(catalogo.ajustarEstoque(1L, 2, "Inventario")).thenReturn(peca);

        mvc.perform(post("/peca-insumo/1/ajustes-estoque")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"delta":2,"motivo":"Inventario"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidade").value(7));
        mvc.perform(delete("/peca-insumo/1"))
                .andExpect(status().isNoContent());

        verify(catalogo).removerPeca(1L);
    }

    @Test
    void rejeitaCamposInvalidosSemChamarServico() throws Exception {
        mvc.perform(post("/peca-insumo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":" ","valor":-1,"quantidade":-1,"tipo":null}
                                """))
                .andExpect(status().isBadRequest());

        mvc.perform(patch("/peca-insumo/1/atualizacao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"valor":-0.01,"quantidade":-1}
                                """))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/peca-insumo/1/ajustes-estoque")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"delta":0,"motivo":" "}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(catalogo);
    }

    @Test
    void rejeitaTipoInvalidoNaListagem() throws Exception {
        mvc.perform(get("/peca-insumo").param("tipo", "INVALIDO"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(catalogo);
    }

    private static PecaInsumo peca(Long id, String nome) {
        var peca = new PecaInsumo();
        peca.id = id;
        peca.nome = nome;
        peca.valor = new BigDecimal("30.00");
        peca.quantidade = 5;
        peca.tipo = PecaInsumo.Tipo.PECA;
        return peca;
    }
}
