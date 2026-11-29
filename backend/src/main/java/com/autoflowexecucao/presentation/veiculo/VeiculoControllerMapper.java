package com.autoflowexecucao.presentation.veiculo;

import com.autoflowexecucao.application.input.veiculo.CadastrarVeiculoCommand;
import com.autoflowexecucao.application.input.veiculo.VeiculoInput;
import com.autoflowexecucao.application.output.veiculo.VeiculoClienteOutput;
import com.autoflowexecucao.application.output.veiculo.VeiculoOutput;
import com.autoflowexecucao.presentation.cliente.response.ClienteVeiculoResponse;
import com.autoflowexecucao.presentation.veiculo.request.VeiculoRequest;
import com.autoflowexecucao.presentation.veiculo.request.VeiculoUpdateRequest;
import com.autoflowexecucao.presentation.veiculo.response.VeiculoResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface VeiculoControllerMapper {

    CadastrarVeiculoCommand toInput(VeiculoRequest request);

    VeiculoInput toInput(VeiculoUpdateRequest request);

    VeiculoResponse toResponse(VeiculoOutput output);

    ClienteVeiculoResponse toResponse(VeiculoClienteOutput output);
}
