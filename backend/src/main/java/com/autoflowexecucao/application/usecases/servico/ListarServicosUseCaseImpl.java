package com.autoflowexecucao.application.usecases.servico;

import com.autoflowexecucao.application.gateway.ServicoGateway;
import com.autoflowexecucao.application.input.servico.PageInput;
import com.autoflowexecucao.application.mapper.ServicoApplicationMapper;
import com.autoflowexecucao.application.output.servico.PageOutput;
import com.autoflowexecucao.application.output.servico.ServicoOutput;
import com.autoflowexecucao.application.port.in.servico.ListarServicosUseCase;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class ListarServicosUseCaseImpl implements ListarServicosUseCase {

    private final ServicoGateway servicoGateway;

    @Override
    public PageOutput<ServicoOutput> execute(PageInput page) {
        var result = servicoGateway.findAllByAtivoTrue(page);
        return new PageOutput<>(result.content().stream()
                .map(ServicoApplicationMapper::toOutput)
                .toList(), result.page(), result.size(), result.totalElements());
    }

}
