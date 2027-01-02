package com.autoflowexecucao.domain;

import com.autoflowexecucao.application.exception.ApplicationException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Agregado de execucao de uma ordem de servico (diagnostico, trabalhos, compromissos e propostas). */
public class OrdemExecucao {
    public enum StatusDiagnostico { EM_DIAGNOSTICO, FINALIZADO }
    public enum StatusServico { PENDENTE, EM_EXECUCAO, FINALIZADO }
    public enum StatusCompromisso { PREPARADO, EM_EXECUCAO, CONCLUIDO }

    public Long ordemServicoId;
    public UUID osId;
    public UUID filialId;
    public String diagnosticoId;
    public String sagaId;
    public String correlationId;
    public String mecanicoId;
    public String mecanicoEmail;
    public String laudo;
    public StatusDiagnostico statusDiagnostico = StatusDiagnostico.EM_DIAGNOSTICO;
    public Instant diagnosticoIniciadoEm;
    public Instant diagnosticoFinalizadoEm;
    public List<ServicoExecucao> servicos = new ArrayList<>();
    public List<Compromisso> compromissos = new ArrayList<>();
    public List<String> propostasAdicionais = new ArrayList<>();

    public static class ItemNecessario {
        public Long pecaInsumoId;
        public String nome;
        public int quantidade;
        public boolean reservado;
        public boolean consumido;
    }

    public static class ServicoExecucao {
        public Long servicoId;
        public String idItemTrabalho;
        public String itemCatalogoId;
        public BigDecimal quantidade;
        public String nome;
        public BigDecimal valor;
        public boolean adicional;
        public StatusServico status = StatusServico.PENDENTE;
        public String compromissoChave;
        public Instant iniciadoEm;
        public Instant finalizadoEm;
        public List<ItemNecessario> itens = new ArrayList<>();
    }

    public static class Compromisso {
        public String chave;
        public String idCompromisso;
        public Integer revisaoCompromisso;
        public String idReserva;
        public String idMensagemPreparacao;
        public String tipo;
        public String sagaId;
        public String orcamentoId;
        public Integer versao;
        public List<Long> servicoIds = new ArrayList<>();
        public StatusCompromisso status = StatusCompromisso.PREPARADO;
        public boolean trabalhoIniciadoPublicado;
    }

    public ServicoExecucao servico(Long servicoId) {
        return servicos.stream().filter(s -> s.servicoId.equals(servicoId)).findFirst()
                .orElseThrow(() -> ApplicationException.notFound(
                        "Servico " + servicoId + " nao pertence a ordem " + ordemServicoId));
    }

    public Compromisso compromisso(String chave) {
        return compromissos.stream().filter(c -> c.chave.equals(chave)).findFirst().orElse(null);
    }

    public boolean algumServicoIniciado() {
        return servicos.stream().anyMatch(s -> s.status != StatusServico.PENDENTE);
    }
}
