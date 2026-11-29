package com.autoflowexecucao.application.usecases.servico;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.gateway.ServicoGateway;
import com.autoflowexecucao.application.mapper.ServicoApplicationMapper;
import com.autoflowexecucao.application.output.servico.ServicoOutput;
import com.autoflowexecucao.application.port.in.servico.BuscarServicoPorIdUseCase;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class BuscarServicoPorIdUseCaseImpl implements BuscarServicoPorIdUseCase {

    private final ServicoGateway servicoGateway;

    @Override
    public ServicoOutput execute(Long id) {
        return servicoGateway.findById(id)
                .map(ServicoApplicationMapper::toOutput)
                .orElseThrow(() -> ApplicationException.notFound(
                        "Serviço não encontrado com o ID: " + id));
    }

}
