package com.autoflowexecucao.presentation.cliente.mapper;

import com.autoflowexecucao.application.input.cliente.ClienteInput;
import com.autoflowexecucao.application.input.cliente.ClienteStatusInput;
import com.autoflowexecucao.application.output.cliente.ClienteOutput;
import com.autoflowexecucao.application.output.cliente.ClienteVeiculoOutput;
import com.autoflowexecucao.presentation.cliente.request.ClienteRequest;
import com.autoflowexecucao.presentation.cliente.request.ClienteStatusRequest;
import com.autoflowexecucao.presentation.cliente.response.ClienteResponse;
import com.autoflowexecucao.presentation.veiculo.response.VeiculoClienteResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ClienteControllerMapper {

    @Mapping(target = "usuarioId", ignore = true)
    @Mapping(target = "status", expression = "java(com.autoflowexecucao.domain.cliente.ClienteStatus.ATIVO)")
    ClienteInput toInput(ClienteRequest request);

    ClienteStatusInput toStatusInput(ClienteStatusRequest request);

    ClienteResponse toResponse(ClienteOutput output);

    VeiculoClienteResponse toResponse(ClienteVeiculoOutput output);
}
