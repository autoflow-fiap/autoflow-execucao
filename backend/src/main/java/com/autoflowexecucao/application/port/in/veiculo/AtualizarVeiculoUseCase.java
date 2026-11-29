package com.autoflowexecucao.application.port.in.veiculo;

import com.autoflowexecucao.application.input.veiculo.VeiculoInput;
import com.autoflowexecucao.application.output.veiculo.VeiculoOutput;

public interface AtualizarVeiculoUseCase {
    VeiculoOutput execute(Long id, VeiculoInput input);
}
