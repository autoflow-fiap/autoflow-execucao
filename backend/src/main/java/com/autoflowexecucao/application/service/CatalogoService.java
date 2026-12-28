package com.autoflowexecucao.application.service;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.domain.MetricaServico;
import com.autoflowexecucao.domain.PecaInsumo;
import com.autoflowexecucao.domain.Servico;
import com.autoflowexecucao.infrastructure.persistence.DocumentoJson;
import com.autoflowexecucao.infrastructure.persistence.DocumentoStore;
import com.autoflowexecucao.infrastructure.persistence.DocumentoStore.Documento;
import com.autoflowexecucao.infrastructure.persistence.DocumentoStore.Operacao;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/** Catalogo de servicos e estoque de pecas/insumos (dados proprios do Execution). */
@Service
public class CatalogoService {
    public static final String PK_SERVICO = "SERVICO";
    public static final String PK_PECA = "PECA";
    public static final String PK_METRICA = "METRICA";

    public record Pagina<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
    }

    private final DocumentoStore store;
    private final DocumentoJson json;

    public CatalogoService(DocumentoStore store, DocumentoJson json) {
        this.store = store;
        this.json = json;
    }

    public static String sk(long id) {
        return String.format("%012d", id);
    }

    // ---------- servicos ----------

    public Servico criarServico(String nome, String descricao, BigDecimal valor) {
        var servico = new Servico();
        servico.id = store.proximoId("servico");
        servico.nome = nome;
        servico.descricao = descricao;
        servico.valor = valor;
        store.gravar(List.of(Operacao.criar(PK_SERVICO, sk(servico.id), json.escrever(servico))));
        return servico;
    }

    public Servico buscarServico(Long id) {
        return store.buscar(PK_SERVICO, sk(id)).map(d -> json.ler(d, Servico.class))
                .orElseThrow(() -> ApplicationException.notFound("Servico " + id + " nao encontrado"));
    }

    public Servico buscarServicoOuNulo(Long id) {
        return store.buscar(PK_SERVICO, sk(id)).map(d -> json.ler(d, Servico.class)).orElse(null);
    }

    public Pagina<Servico> listarServicos(int page, int size) {
        return paginar(store.listar(PK_SERVICO).stream().map(d -> json.ler(d, Servico.class)).toList(),
                s -> s.ativo, page, size);
    }

    public Servico atualizarServico(Long id, String nome, String descricao, BigDecimal valor) {
        Documento documento = store.buscar(PK_SERVICO, sk(id))
                .orElseThrow(() -> ApplicationException.notFound("Servico " + id + " nao encontrado"));
        Servico servico = json.ler(documento, Servico.class);
        if (nome != null) servico.nome = nome;
        if (descricao != null) servico.descricao = descricao;
        if (valor != null) servico.valor = valor;
        store.gravar(List.of(Operacao.substituir(PK_SERVICO, sk(id), json.escrever(servico), documento.versao())));
        return servico;
    }

    public void inativarServico(Long id) {
        Documento documento = store.buscar(PK_SERVICO, sk(id))
                .orElseThrow(() -> ApplicationException.notFound("Servico " + id + " nao encontrado"));
        Servico servico = json.ler(documento, Servico.class);
        servico.ativo = false;
        store.gravar(List.of(Operacao.substituir(PK_SERVICO, sk(id), json.escrever(servico), documento.versao())));
    }

    public List<MetricaServico> metricas() {
        return store.listar(PK_METRICA).stream().map(d -> json.ler(d, MetricaServico.class))
                .sorted(Comparator.comparing(m -> m.servicoId)).toList();
    }

    // ---------- pecas e insumos ----------

    public PecaInsumo criarPeca(String nome, BigDecimal valor, int quantidade, PecaInsumo.Tipo tipo) {
        var peca = new PecaInsumo();
        peca.id = store.proximoId("peca");
        peca.nome = nome;
        peca.valor = valor;
        peca.quantidade = quantidade;
        peca.tipo = tipo;
        store.gravar(List.of(Operacao.criar(PK_PECA, sk(peca.id), json.escrever(peca))));
        return peca;
    }

    public PecaInsumo buscarPeca(Long id) {
        return store.buscar(PK_PECA, sk(id)).map(d -> json.ler(d, PecaInsumo.class))
                .orElseThrow(() -> ApplicationException.notFound("Peca/insumo " + id + " nao encontrado"));
    }

    public Pagina<PecaInsumo> listarPecas(String nome, PecaInsumo.Tipo tipo, int page, int size) {
        Predicate<PecaInsumo> filtro = p -> (nome == null || nome.isBlank()
                || p.nome.toLowerCase().contains(nome.toLowerCase())) && (tipo == null || p.tipo == tipo);
        return paginar(store.listar(PK_PECA).stream().map(d -> json.ler(d, PecaInsumo.class)).toList(),
                filtro, page, size);
    }

    public PecaInsumo atualizarPeca(Long id, String nome, BigDecimal valor, Integer quantidade,
                                    PecaInsumo.Tipo tipo) {
        Documento documento = store.buscar(PK_PECA, sk(id))
                .orElseThrow(() -> ApplicationException.notFound("Peca/insumo " + id + " nao encontrado"));
        PecaInsumo peca = json.ler(documento, PecaInsumo.class);
        if (nome != null) peca.nome = nome;
        if (valor != null) peca.valor = valor;
        if (tipo != null) peca.tipo = tipo;
        if (quantidade != null) {
            if (quantidade < peca.reservado) {
                throw ApplicationException.conflict("Quantidade menor que a reserva ativa (" + peca.reservado + ")");
            }
            peca.quantidade = quantidade;
        }
        store.gravar(List.of(Operacao.substituir(PK_PECA, sk(id), json.escrever(peca), documento.versao())));
        return peca;
    }

    public PecaInsumo ajustarEstoque(Long id, int delta, String motivo) {
        if (delta == 0) throw ApplicationException.badRequest("Ajuste de estoque nao pode ser zero");
        Documento documento = store.buscar(PK_PECA, sk(id))
                .orElseThrow(() -> ApplicationException.notFound("Peca/insumo " + id + " nao encontrado"));
        PecaInsumo peca = json.ler(documento, PecaInsumo.class);
        if (peca.quantidade + delta < peca.reservado) {
            throw ApplicationException.conflict("Ajuste deixaria o estoque abaixo da reserva ativa");
        }
        peca.quantidade += delta;
        store.gravar(List.of(Operacao.substituir(PK_PECA, sk(id), json.escrever(peca), documento.versao())));
        return peca;
    }

    public void removerPeca(Long id) {
        Documento documento = store.buscar(PK_PECA, sk(id))
                .orElseThrow(() -> ApplicationException.notFound("Peca/insumo " + id + " nao encontrado"));
        if (json.ler(documento, PecaInsumo.class).reservado > 0) {
            throw ApplicationException.conflict("Peca/insumo possui reserva ativa");
        }
        store.gravar(List.of(Operacao.remover(PK_PECA, sk(id), documento.versao())));
    }

    private static <T> Pagina<T> paginar(List<T> todos, Predicate<T> filtro, int page, int size) {
        if (page < 0 || size < 1) throw ApplicationException.badRequest("Paginacao invalida");
        List<T> filtrados = todos.stream().filter(filtro).toList();
        int de = (int) Math.min((long) page * size, filtrados.size());
        int ate = Math.min(de + size, filtrados.size());
        int paginas = (int) Math.ceil(filtrados.size() / (double) size);
        return new Pagina<>(filtrados.subList(de, ate), page, size, filtrados.size(), paginas);
    }
}
