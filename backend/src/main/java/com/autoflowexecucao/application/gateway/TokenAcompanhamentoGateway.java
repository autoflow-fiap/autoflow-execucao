package com.autoflowexecucao.application.gateway;

import com.autoflowexecucao.application.output.ordemservico.acompanhamento.TokenAcompanhamentoOutput;

public interface TokenAcompanhamentoGateway {

    TokenAcompanhamentoOutput gerar();

    String calcularHash(String token);
}