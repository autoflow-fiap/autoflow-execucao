package com.autoflowexecucao.application.usecases.veiculo;

import com.autoflowexecucao.application.gateway.VeiculoGateway;
import com.autoflowexecucao.application.input.veiculo.PageInput;
import com.autoflowexecucao.application.input.veiculo.VeiculoFiltro;
import com.autoflowexecucao.application.input.veiculo.VeiculoInput;
import com.autoflowexecucao.application.output.veiculo.PageOutput;
import com.autoflowexecucao.application.output.veiculo.VeiculoOutput;
import com.autoflowexecucao.application.port.in.veiculo.ListarVeiculosUseCase;
import com.autoflowexecucao.application.security.ClienteAutenticadoService;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class ListarVeiculosUseCaseImpl implements ListarVeiculosUseCase {

    private final VeiculoGateway veiculoGateway;
    private final ClienteAutenticadoService clienteAutenticadoService;

    @Override
    public PageOutput<VeiculoOutput> execute(VeiculoInput filtro, PageInput page) {
        Long clienteId = clienteAutenticadoService.getClienteId().orElse(null);

        VeiculoFiltro filtroEfetivo = new VeiculoFiltro(
                filtro.placa(),
                filtro.marca(),
                filtro.modelo(),
                filtro.ano(),
                clienteId);

        return veiculoGateway.findAll(filtroEfetivo, page);
    }
}
