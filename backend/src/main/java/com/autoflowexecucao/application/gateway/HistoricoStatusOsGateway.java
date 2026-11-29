package com.autoflowexecucao.application.gateway;

import com.autoflowexecucao.domain.ordemservico.HistoricoStatusOs;

import java.util.List;

public interface HistoricoStatusOsGateway {

    HistoricoStatusOs save(HistoricoStatusOs historico);

    List<HistoricoStatusOs> findByOrdemServicoIdOrderByRegistradoEmAsc(
            Long ordemServicoId);

    List<HistoricoStatusOs> findByNumeroOsOrderByRegistradoEmAsc(
            String numeroOs);
}
