package com.autoflowexecucao.application.usecases.servico;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.gateway.ServicoGateway;
import com.autoflowexecucao.application.input.servico.ServicoInput;
import com.autoflowexecucao.application.mapper.ServicoApplicationMapper;
import com.autoflowexecucao.application.output.servico.ServicoOutput;
import com.autoflowexecucao.application.port.in.servico.CriarServicoUseCase;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class CriarServicoUseCaseImpl implements CriarServicoUseCase {

    private final ServicoGateway servicoGateway;

    @Override
    public ServicoOutput execute(ServicoInput input) {
        if (servicoGateway.existsByNomeIgnoreCase(input.nome())) {
            throw ApplicationException.conflict("Serviço já foi cadastrado");
        }

        return ServicoApplicationMapper.toOutput(
                servicoGateway.save(ServicoApplicationMapper.toDomain(input)));
    }

}
