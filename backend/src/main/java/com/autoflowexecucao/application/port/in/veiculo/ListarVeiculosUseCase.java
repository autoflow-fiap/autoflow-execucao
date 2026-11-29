package com.autoflowexecucao.application.port.in.veiculo;

import com.autoflowexecucao.application.input.veiculo.PageInput;
import com.autoflowexecucao.application.input.veiculo.VeiculoInput;
import com.autoflowexecucao.application.output.veiculo.PageOutput;
import com.autoflowexecucao.application.output.veiculo.VeiculoOutput;

public interface ListarVeiculosUseCase {
    PageOutput<VeiculoOutput> execute(VeiculoInput filtro, PageInput page);
}
