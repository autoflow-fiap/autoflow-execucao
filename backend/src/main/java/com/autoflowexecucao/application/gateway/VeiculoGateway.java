package com.autoflowexecucao.application.gateway;

import com.autoflowexecucao.application.input.veiculo.CadastrarVeiculoCommand;
import com.autoflowexecucao.application.input.veiculo.PageInput;
import com.autoflowexecucao.application.input.veiculo.VeiculoFiltro;
import com.autoflowexecucao.application.input.veiculo.VeiculoInput;
import com.autoflowexecucao.application.output.veiculo.PageOutput;
import com.autoflowexecucao.application.output.veiculo.VeiculoOutput;

import java.util.Optional;

public interface VeiculoGateway {

    VeiculoOutput save(CadastrarVeiculoCommand input, Long clienteId);

    VeiculoOutput update(Long id, VeiculoInput input);

    Optional<VeiculoOutput> findById(Long id);

    Optional<VeiculoOutput> findByPlaca(String placa);

    boolean existsByPlaca(String placa);

    PageOutput<VeiculoOutput> findAll(VeiculoFiltro filtro, PageInput page);

    boolean existsById(Long id);

    void deleteById(Long id);
}
