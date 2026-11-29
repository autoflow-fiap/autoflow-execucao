package com.autoflowexecucao.application.usecases.ordemservico.reparoadicional;

import com.autoflowexecucao.application.gateway.OrcamentoNotificacaoGateway;
import com.autoflowexecucao.application.input.notificacao.OrcamentoNotificacao;
import com.autoflowexecucao.application.output.orcamento.OrcamentoPublicacao;
import com.autoflowexecucao.domain.orcamento.Orcamento;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class NotificarOrcamentoReparoAdicionalService {

    private final OrcamentoNotificacaoGateway gateway;

    public NotificarOrcamentoReparoAdicionalService(OrcamentoNotificacaoGateway gateway) {
        this.gateway = gateway;
    }

    public void tentarNotificar(Orcamento orcamento, OrcamentoPublicacao publicacao) {
        try {
            var cliente = orcamento.getCliente();
            gateway.notificar(new OrcamentoNotificacao(orcamento.getId(), orcamento.getTipo(), orcamento.getNumeroOs(),
                    cliente.getNome(), cliente.getEmail(), publicacao.urlPdf(), publicacao.urlDecisao()));
        } catch (Exception exception) {
            log.error("Falha ao notificar cliente sobre orçamento complementar", exception);
        }
    }
}
