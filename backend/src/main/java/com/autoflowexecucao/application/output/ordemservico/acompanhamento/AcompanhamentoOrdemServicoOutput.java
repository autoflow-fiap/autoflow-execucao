package com.autoflowexecucao.application.output.ordemservico.acompanhamento;

import com.autoflowexecucao.domain.orcamento.StatusOrcamento;
import com.autoflowexecucao.domain.ordemservico.StatusOrdemServico;

import java.time.LocalDateTime;
import java.util.List;

public record AcompanhamentoOrdemServicoOutput(
        String numeroOs,
        String placa,
        StatusOrdemServico statusAtual,
        LocalDateTime dataAbertura,
        LocalDateTime ultimaAtualizacao,
        List<ServicoSolicitadoOutput> servicosSolicitados,
        OrcamentoResumoOutput orcamentoAtual,
        StatusOrcamento situacaoAprovacao,
        String mensagemParaCliente,
        List<HistoricoStatusOsOutput> historicoStatus

) {
}
