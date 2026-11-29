package com.autoflowexecucao.application.usecases.orcamento;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.gateway.OrcamentoGateway;
import com.autoflowexecucao.application.gateway.OrcamentoPublicacaoGateway;
import com.autoflowexecucao.application.port.in.orcamento.ConsultarOrcamentoPorTokenUseCase;
import com.autoflowexecucao.domain.orcamento.Orcamento;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class ConsultarOrcamentoPorTokenUseCaseImpl implements ConsultarOrcamentoPorTokenUseCase {
    private final OrcamentoGateway orcamentoGateway;
    private final OrcamentoPublicacaoGateway publicacaoGateway;

    @Override
    public Orcamento execute(Long id, String token) {
        Orcamento orcamento = orcamentoGateway.findById(id)
                .orElseThrow(() -> ApplicationException.notFound("Orçamento não encontrado"));
        if (!publicacaoGateway.validarToken(orcamento, token)) {
            throw ApplicationException.unauthorized("Token invalido");
        }
        return orcamento;
    }
}
