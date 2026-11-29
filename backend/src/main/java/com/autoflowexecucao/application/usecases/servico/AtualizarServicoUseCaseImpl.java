package com.autoflowexecucao.application.usecases.servico;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.gateway.ServicoGateway;
import com.autoflowexecucao.application.input.servico.ServicoInput;
import com.autoflowexecucao.application.mapper.ServicoApplicationMapper;
import com.autoflowexecucao.application.output.servico.ServicoOutput;
import com.autoflowexecucao.application.port.in.servico.AtualizarServicoUseCase;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class AtualizarServicoUseCaseImpl implements AtualizarServicoUseCase {

    private final ServicoGateway servicoGateway;

    @Override
    public ServicoOutput execute(Long id, ServicoInput input) {
        var existente = servicoGateway.findById(id)
                .orElseThrow(() -> ApplicationException.notFound(
                        "Serviço não encontrado com o ID: " + id));
        return ServicoApplicationMapper.toOutput(servicoGateway.update(
                ServicoApplicationMapper.toDomain(id, input, existente.ativo())));
    }

}
