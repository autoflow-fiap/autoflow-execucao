package com.autoflowexecucao.infrastructure.orcamento;

import com.autoflowexecucao.application.gateway.OrcamentoComplementarGateway;
import com.autoflowexecucao.application.gateway.OrcamentoGateway;
import com.autoflowexecucao.application.gateway.OrcamentoVersioningGateway;
import com.autoflowexecucao.application.usecases.orcamento.OrcamentoFactory;
import com.autoflowexecucao.domain.orcamento.Orcamento;
import com.autoflowexecucao.domain.orcamento.TipoOrcamento;
import com.autoflowexecucao.domain.ordemservico.OrdemServico;
import com.autoflowexecucao.domain.ordemservico.reparoadicional.ReparoAdicional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class OrcamentoComplementarAdapter implements OrcamentoComplementarGateway {

    private final OrcamentoVersioningGateway versioningGateway;
    private final OrcamentoFactory factory;
    private final OrcamentoGateway orcamentoGateway;

    @Override
    public Orcamento criarESalvar(
            OrdemServico ordemServico,
            ReparoAdicional reparo,
            LocalDateTime criadoEm
    ) {
        int versao = versioningGateway.proximaVersao(ordemServico.getId(), TipoOrcamento.COMPLEMENTAR);
        Orcamento orcamento = factory.criarAdicionalDisponivel(
                ordemServico,
                reparo,
                versao,
                criadoEm
        );
        return orcamentoGateway.save(orcamento);
    }
}
