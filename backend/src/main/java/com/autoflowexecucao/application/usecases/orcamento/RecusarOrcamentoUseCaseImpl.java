package com.autoflowexecucao.application.usecases.orcamento;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.gateway.OrcamentoGateway;
import com.autoflowexecucao.application.gateway.OrdemServicoGateway;
import com.autoflowexecucao.application.port.in.orcamento.RecusarOrcamentoUseCase;
import com.autoflowexecucao.application.port.in.ordemservico.reparoadicional.RecusarReparoAdicionalPorOrcamentoUseCase;
import com.autoflowexecucao.application.transaction.TransactionalUseCase;
import com.autoflowexecucao.application.usecases.ordemservico.RegistrarHistoricoStatusOsService;
import com.autoflowexecucao.domain.orcamento.Orcamento;
import com.autoflowexecucao.domain.orcamento.StatusOrcamento;
import com.autoflowexecucao.domain.ordemservico.OrdemServico;
import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.LocalDateTime;


@RequiredArgsConstructor
public class RecusarOrcamentoUseCaseImpl implements RecusarOrcamentoUseCase {

    private final RecusarReparoAdicionalPorOrcamentoUseCase recusarReparoAdicionalPorOrcamentoUseCase;
    private final OrcamentoGateway orcamentoGateway;
    private final OrdemServicoGateway ordemServicoGateway;
    private final RegistrarHistoricoStatusOsService registrarHistoricoStatusOs;
    private final Clock clock;

    @TransactionalUseCase
    @Override
    public Orcamento execute(Orcamento orcamento, String motivo, String assinaturaNome) {
        if (orcamento.getStatus() == StatusOrcamento.APROVADO) {
            throw ApplicationException.badRequest("Orçamento já aprovado, não é possivel recusar");
        }
        if (orcamento.getStatus() == StatusOrcamento.REPROVADO) {
            return orcamento;
        }

        if (orcamento.getStatus() != StatusOrcamento.DISPONIVEL) {
            throw ApplicationException.badRequest("Orçamento não esta disponivel");
        }

        String motivoNormalizado = null;
        if (motivo != null) {
            motivoNormalizado = motivo.trim();
            if (motivoNormalizado.length() > 500) {
                throw ApplicationException.badRequest(
                        "Motivo da recusa deve ter no máximo 500 caracteres");
            }
            motivoNormalizado = motivoNormalizado.isBlank() ? null : motivoNormalizado;
        }
        orcamento.recusar(motivoNormalizado, assinaturaNome, LocalDateTime.now(clock));

        Orcamento orcamentoSalvo = orcamentoGateway.save(orcamento);

        if (recusarReparoAdicionalPorOrcamentoUseCase.executeSeExistir(
                orcamento.getId(), orcamento.getRecusaMotivo())) {
            return orcamentoSalvo;
        }

        OrdemServico ordemServico = ordemServicoGateway.findByNumeroOs(orcamento.getNumeroOs())
                .orElseThrow(() -> ApplicationException.notFound("OS nao encontrada"));
        ordemServico.finalizarPorOrcamentoRecusado(LocalDateTime.now(clock));
        ordemServicoGateway.save(ordemServico);
        registrarHistoricoStatusOs.registrar(ordemServico);
        return orcamentoSalvo;
    }
}
