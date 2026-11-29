package com.autoflowexecucao.presentation.servico;

import com.autoflowexecucao.application.input.servico.ServicoInput;
import com.autoflowexecucao.application.output.servico.ServicoOutput;
import com.autoflowexecucao.application.output.servico.TempoMedioServicoMetricaOutput;
import com.autoflowexecucao.presentation.servico.request.ServicoRequest;
import com.autoflowexecucao.presentation.servico.response.ServicoResponse;
import com.autoflowexecucao.presentation.servico.response.TempoMedioServicoResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ServicoControllerMapper {

    ServicoInput toInput(ServicoRequest request);

    ServicoResponse toResponse(ServicoOutput output);

    TempoMedioServicoResponse toResponse(TempoMedioServicoMetricaOutput output);
}
