package com.autoflowexecucao.infrastructure.persistence;

import java.util.List;
import java.util.Optional;

/**
 * Porta de persistencia orientada a documentos (chave de particao + chave de ordenacao).
 * Todas as escritas de um mesmo {@link #gravar(List)} sao atomicas.
 */
public interface DocumentoStore {

    Optional<Documento> buscar(String pk, String sk);

    List<Documento> listar(String pk);

    /** Mensagens de outbox pendentes cujo proximoEnvio e anterior ou igual a {@code ate} (ISO-8601). */
    List<Documento> pendentes(String ate, int limite);

    /** Aplica todas as operacoes ou nenhuma; falha de condicao lanca {@link ConflitoDeVersaoException}. */
    void gravar(List<Operacao> operacoes);

    long proximoId(String contador);

    record Documento(String pk, String sk, String json, long versao, String proximoEnvio) {
    }

    /**
     * @param versaoEsperada ignorada em CRIAR; em SUBSTITUIR e REMOVER, a versao lida (otimista).
     * @param proximoEnvio   quando nao nulo, indexa o item como pendente de publicacao (outbox).
     */
    record Operacao(Tipo tipo, String pk, String sk, String json, long versaoEsperada, String proximoEnvio) {
        public enum Tipo { CRIAR, SUBSTITUIR, REMOVER }

        public static Operacao criar(String pk, String sk, String json) {
            return new Operacao(Tipo.CRIAR, pk, sk, json, 0, null);
        }

        public static Operacao criarPendente(String pk, String sk, String json, String proximoEnvio) {
            return new Operacao(Tipo.CRIAR, pk, sk, json, 0, proximoEnvio);
        }

        public static Operacao substituir(String pk, String sk, String json, long versaoEsperada) {
            return new Operacao(Tipo.SUBSTITUIR, pk, sk, json, versaoEsperada, null);
        }

        public static Operacao substituirPendente(String pk, String sk, String json, long versaoEsperada,
                                                  String proximoEnvio) {
            return new Operacao(Tipo.SUBSTITUIR, pk, sk, json, versaoEsperada, proximoEnvio);
        }

        public static Operacao remover(String pk, String sk, long versaoEsperada) {
            return new Operacao(Tipo.REMOVER, pk, sk, null, versaoEsperada, null);
        }
    }
}
