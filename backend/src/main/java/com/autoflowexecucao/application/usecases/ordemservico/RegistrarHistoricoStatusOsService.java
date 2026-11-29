package com.autoflowexecucao.application.usecases.ordemservico;

import com.autoflowexecucao.application.gateway.HistoricoStatusOsGateway;
import com.autoflowexecucao.domain.ordemservico.HistoricoStatusOs;
import com.autoflowexecucao.domain.ordemservico.OrdemServico;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class RegistrarHistoricoStatusOsService {

    private final HistoricoStatusOsGateway historicoGateway;
    private final Clock clock;

    public void registrar(OrdemServico ordemServico) {
        historicoGateway.save(HistoricoStatusOs.criar(
                ordemServico.getId(),
                ordemServico.getStatus(),
                StatusOrdemServicoMensagemPolicy.mensagem(ordemServico.getStatus()),
                ordemServico.getNumeroOs(), LocalDateTime.now(clock)));
    }
}
