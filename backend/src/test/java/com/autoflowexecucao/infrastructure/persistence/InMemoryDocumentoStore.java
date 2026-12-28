package com.autoflowexecucao.infrastructure.persistence;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Implementacao em memoria com a mesma semantica de condicao/versao, para testes. */
public class InMemoryDocumentoStore implements DocumentoStore {
    private final Map<String, Documento> itens = new TreeMap<>();
    private final Map<String, AtomicLong> contadores = new ConcurrentHashMap<>();

    private static String chave(String pk, String sk) {
        return pk + "\u0000" + sk;
    }

    @Override
    public synchronized Optional<Documento> buscar(String pk, String sk) {
        return Optional.ofNullable(itens.get(chave(pk, sk)));
    }

    @Override
    public synchronized List<Documento> listar(String pk) {
        return itens.values().stream().filter(d -> d.pk().equals(pk)).toList();
    }

    @Override
    public synchronized List<Documento> pendentes(String ate, int limite) {
        return itens.values().stream()
                .filter(d -> d.proximoEnvio() != null && d.proximoEnvio().compareTo(ate) <= 0)
                .sorted(java.util.Comparator.comparing(Documento::proximoEnvio)).limit(limite).toList();
    }

    @Override
    public synchronized void gravar(List<Operacao> operacoes) {
        Map<String, Documento> copia = new TreeMap<>(itens);
        for (Operacao op : operacoes) {
            String k = chave(op.pk(), op.sk());
            Documento atual = copia.get(k);
            switch (op.tipo()) {
                case CRIAR -> {
                    if (atual != null) throw new ConflitoDeVersaoException("Item ja existe: " + k);
                    copia.put(k, new Documento(op.pk(), op.sk(), op.json(), 1, op.proximoEnvio()));
                }
                case SUBSTITUIR -> {
                    if (atual == null || atual.versao() != op.versaoEsperada()) {
                        throw new ConflitoDeVersaoException("Versao divergente: " + k);
                    }
                    copia.put(k, new Documento(op.pk(), op.sk(), op.json(), op.versaoEsperada() + 1,
                            op.proximoEnvio()));
                }
                case REMOVER -> {
                    if (atual == null || atual.versao() != op.versaoEsperada()) {
                        throw new ConflitoDeVersaoException("Versao divergente: " + k);
                    }
                    copia.remove(k);
                }
            }
        }
        itens.clear();
        itens.putAll(copia);
    }

    @Override
    public long proximoId(String contador) {
        return contadores.computeIfAbsent(contador, c -> new AtomicLong()).incrementAndGet();
    }

    public synchronized List<Documento> todos() {
        return new ArrayList<>(itens.values());
    }
}
