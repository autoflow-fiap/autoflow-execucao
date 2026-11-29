package com.autoflowexecucao.presentation.pecainsumo;

import com.autoflowexecucao.application.input.pecainsumo.PecaInsumoInput;
import com.autoflowexecucao.application.output.pecainsumo.PecaInsumoOutput;
import com.autoflowexecucao.presentation.pecainsumo.request.PecaInsumoRequest;
import com.autoflowexecucao.presentation.pecainsumo.response.PecaInsumoResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PecaInsumoControllerMapper {
    PecaInsumoInput toInput(PecaInsumoRequest request);

    PecaInsumoResponse toResponse(PecaInsumoOutput output);
}
