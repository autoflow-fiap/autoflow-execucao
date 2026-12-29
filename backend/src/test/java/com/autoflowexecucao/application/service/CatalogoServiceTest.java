package com.autoflowexecucao.application.service;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.domain.PecaInsumo;
import com.autoflowexecucao.domain.Servico;
import com.autoflowexecucao.infrastructure.persistence.DocumentoJson;
import com.autoflowexecucao.infrastructure.persistence.DocumentoStore.Operacao;
import com.autoflowexecucao.infrastructure.persistence.InMemoryDocumentoStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CatalogoServiceTest {
    private InMemoryDocumentoStore store;
    private DocumentoJson json;
    private CatalogoService catalogo;

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = Jackson2ObjectMapperBuilder.json().build();
        store = new InMemoryDocumentoStore();
        json = new DocumentoJson(mapper);
        catalogo = new CatalogoService(store, json);
    }

    @Test
    void criaBuscaAtualizaEInativaServico() {
        Servico criado = catalogo.criarServico("Diagnostico", "Inicial", new BigDecimal("100.00"));

        assertEquals(1L, criado.id);
        assertTrue(catalogo.buscarServico(criado.id).ativo);
        assertEquals("000000000001", CatalogoService.sk(criado.id));

        Servico atualizado = catalogo.atualizarServico(
                criado.id, "Diagnostico completo", null, new BigDecimal("125.00"));

        assertEquals("Diagnostico completo", atualizado.nome);
        assertEquals("Inicial", atualizado.descricao);
        assertEquals(new BigDecimal("125.00"), atualizado.valor);

        catalogo.inativarServico(criado.id);
        assertFalse(catalogo.buscarServico(criado.id).ativo);
        assertTrue(catalogo.listarServicos(0, 10).content().isEmpty());
    }

    @Test
    void listaServicosSomenteAtivosComPaginacao() {
        for (int i = 1; i <= 3; i++) {
            catalogo.criarServico("Servico " + i, null, BigDecimal.valueOf(i));
        }
        catalogo.inativarServico(2L);

        CatalogoService.Pagina<Servico> pagina = catalogo.listarServicos(1, 1);

        assertEquals(1, pagina.content().size());
        assertEquals(3L, pagina.content().get(0).id);
        assertEquals(1, pagina.page());
        assertEquals(1, pagina.size());
        assertEquals(2, pagina.totalElements());
        assertEquals(2, pagina.totalPages());
    }

    @Test
    void rejeitaPaginacaoInvalida() {
        assertErro(ApplicationException.ErrorType.BAD_REQUEST, () -> catalogo.listarServicos(-1, 10));
        assertErro(ApplicationException.ErrorType.BAD_REQUEST, () -> catalogo.listarServicos(0, 0));
        assertErro(ApplicationException.ErrorType.BAD_REQUEST,
                () -> catalogo.listarPecas(null, null, 0, 0));
    }

    @Test
    void falhaAoBuscarAtualizarOuInativarServicoInexistente() {
        assertErro(ApplicationException.ErrorType.NOT_FOUND, () -> catalogo.buscarServico(99L));
        assertNull(catalogo.buscarServicoOuNulo(99L));
        assertErro(ApplicationException.ErrorType.NOT_FOUND,
                () -> catalogo.atualizarServico(99L, "x", null, null));
        assertErro(ApplicationException.ErrorType.NOT_FOUND, () -> catalogo.inativarServico(99L));
    }

    @Test
    void filtraPecasPorNomeSemDiferenciarMaiusculasETipo() {
        catalogo.criarPeca("Filtro de oleo", new BigDecimal("30"), 5, PecaInsumo.Tipo.PECA);
        catalogo.criarPeca("Oleo 5W30", new BigDecimal("45"), 8, PecaInsumo.Tipo.INSUMO);
        catalogo.criarPeca("Pastilha", new BigDecimal("120"), 2, PecaInsumo.Tipo.PECA);

        CatalogoService.Pagina<PecaInsumo> pagina =
                catalogo.listarPecas("OLEO", PecaInsumo.Tipo.INSUMO, 0, 10);

        assertEquals(1, pagina.totalElements());
        assertEquals("Oleo 5W30", pagina.content().get(0).nome);
        assertEquals(1, pagina.totalPages());
    }

    @Test
    void atualizaPecaPreservandoCamposNaoInformados() {
        PecaInsumo criada = catalogo.criarPeca("Filtro", new BigDecimal("30"), 5, PecaInsumo.Tipo.PECA);

        PecaInsumo atualizada = catalogo.atualizarPeca(
                criada.id, null, new BigDecimal("35"), 7, PecaInsumo.Tipo.INSUMO);

        assertEquals("Filtro", atualizada.nome);
        assertEquals(new BigDecimal("35"), atualizada.valor);
        assertEquals(7, atualizada.quantidade);
        assertEquals(PecaInsumo.Tipo.INSUMO, atualizada.tipo);
    }

    @Test
    void atualizaDescricaoDeServicoSemSobrescreverNomeOuValor() {
        Servico criado = catalogo.criarServico("Alinhamento", "Inicial", new BigDecimal("80.00"));

        Servico atualizado = catalogo.atualizarServico(criado.id, null, "Geometria completa", null);

        assertEquals("Alinhamento", atualizado.nome);
        assertEquals("Geometria completa", atualizado.descricao);
        assertEquals(new BigDecimal("80.00"), atualizado.valor);
    }

    @Test
    void listagemDePecasAceitaFiltrosOpcionaisAusentesOuEmBranco() {
        catalogo.criarPeca("Filtro", new BigDecimal("30"), 5, PecaInsumo.Tipo.PECA);
        catalogo.criarPeca("Oleo", new BigDecimal("45"), 8, PecaInsumo.Tipo.INSUMO);

        CatalogoService.Pagina<PecaInsumo> semFiltros = catalogo.listarPecas(null, null, 0, 10);
        CatalogoService.Pagina<PecaInsumo> nomeEmBranco = catalogo.listarPecas("  ", null, 0, 10);
        CatalogoService.Pagina<PecaInsumo> somenteTipo =
                catalogo.listarPecas(null, PecaInsumo.Tipo.INSUMO, 0, 10);

        assertEquals(2, semFiltros.totalElements());
        assertEquals(2, nomeEmBranco.totalElements());
        assertEquals(List.of("Oleo"), somenteTipo.content().stream().map(item -> item.nome).toList());
    }

    @Test
    void atualizarPecaSemAlteracoesPreservaTodosOsCampos() {
        PecaInsumo criada = catalogo.criarPeca("Pastilha", new BigDecimal("120"), 4, PecaInsumo.Tipo.PECA);

        PecaInsumo atualizada = catalogo.atualizarPeca(criada.id, null, null, null, null);

        assertEquals("Pastilha", atualizada.nome);
        assertEquals(new BigDecimal("120"), atualizada.valor);
        assertEquals(4, atualizada.quantidade);
        assertEquals(PecaInsumo.Tipo.PECA, atualizada.tipo);
    }

    @Test
    void rejeitaConsumoMaiorQueReservaAtiva() {
        PecaInsumo peca = new PecaInsumo();
        peca.nome = "Filtro";
        peca.quantidade = 4;
        peca.reservado = 1;

        assertErro(ApplicationException.ErrorType.CONFLICT, () -> peca.consumir(2));
        assertEquals(4, peca.quantidade);
        assertEquals(1, peca.reservado);
    }

    @Test
    void impedeQuantidadeFisicaAbaixoDaReserva() {
        PecaInsumo peca = catalogo.criarPeca("Filtro", new BigDecimal("30"), 5, PecaInsumo.Tipo.PECA);
        reservar(peca.id, 3);

        assertErro(ApplicationException.ErrorType.CONFLICT,
                () -> catalogo.atualizarPeca(peca.id, null, null, 2, null));
        assertEquals(5, catalogo.buscarPeca(peca.id).quantidade);
        assertEquals(3, catalogo.buscarPeca(peca.id).reservado);
    }

    @Test
    void ajustaEstoqueEMantemReserva() {
        PecaInsumo peca = catalogo.criarPeca("Filtro", new BigDecimal("30"), 5, PecaInsumo.Tipo.PECA);
        reservar(peca.id, 2);

        PecaInsumo ajustada = catalogo.ajustarEstoque(peca.id, -3, "Inventario");

        assertEquals(2, ajustada.quantidade);
        assertEquals(2, ajustada.reservado);
        assertEquals(0, ajustada.disponivel());
    }

    @Test
    void rejeitaAjustesInvalidos() {
        PecaInsumo peca = catalogo.criarPeca("Filtro", new BigDecimal("30"), 5, PecaInsumo.Tipo.PECA);
        reservar(peca.id, 2);

        assertErro(ApplicationException.ErrorType.BAD_REQUEST, () -> catalogo.ajustarEstoque(peca.id, 0, "x"));
        assertErro(ApplicationException.ErrorType.CONFLICT, () -> catalogo.ajustarEstoque(peca.id, -4, "x"));
        assertErro(ApplicationException.ErrorType.NOT_FOUND, () -> catalogo.ajustarEstoque(99L, 1, "x"));
    }

    @Test
    void removePecaSemReservaERejeitaPecaReservada() {
        PecaInsumo reservada = catalogo.criarPeca("Filtro", new BigDecimal("30"), 5, PecaInsumo.Tipo.PECA);
        PecaInsumo livre = catalogo.criarPeca("Pneu", new BigDecimal("500"), 4, PecaInsumo.Tipo.PECA);
        reservar(reservada.id, 1);

        assertErro(ApplicationException.ErrorType.CONFLICT, () -> catalogo.removerPeca(reservada.id));
        assertDoesNotThrow(() -> catalogo.removerPeca(livre.id));
        assertErro(ApplicationException.ErrorType.NOT_FOUND, () -> catalogo.buscarPeca(livre.id));
        assertErro(ApplicationException.ErrorType.NOT_FOUND, () -> catalogo.removerPeca(99L));
    }

    private void reservar(Long id, int quantidade) {
        var documento = store.buscar(CatalogoService.PK_PECA, CatalogoService.sk(id)).orElseThrow();
        PecaInsumo peca = json.ler(documento, PecaInsumo.class);
        peca.reservar(quantidade);
        store.gravar(List.of(Operacao.substituir(
                CatalogoService.PK_PECA, CatalogoService.sk(id), json.escrever(peca), documento.versao())));
    }

    private static void assertErro(ApplicationException.ErrorType tipo, Runnable operacao) {
        ApplicationException exception = assertThrows(ApplicationException.class, operacao::run);
        assertEquals(tipo, exception.type());
    }
}
