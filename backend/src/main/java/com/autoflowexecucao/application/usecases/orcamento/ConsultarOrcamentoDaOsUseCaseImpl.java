package com.autoflowexecucao.application.usecases.orcamento;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.gateway.OrcamentoGateway;
import com.autoflowexecucao.application.port.in.orcamento.ConsultarOrcamentoDaOsUseCase;
import com.autoflowexecucao.domain.orcamento.Orcamento;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class ConsultarOrcamentoDaOsUseCaseImpl implements ConsultarOrcamentoDaOsUseCase {
    private final OrcamentoGateway orcamentoGateway;

    @Override
    public Orcamento execute(Long id, String numeroOs) {
        Orcamento orcamento = orcamentoGateway.findById(id)
                .orElseThrow(() -> ApplicationException.notFound("Orçamento não encontrado"));
        if (!orcamento.getNumeroOs().equals(numeroOs)) {
            throw ApplicationException.notFound(
                    "Orçamento não encontrado para esta ordem de serviço");
        }
        return orcamento;
    }
}
