package com.autoflowexecucao.application.port.in.ordemservico.reparoadicional;

import com.autoflowexecucao.domain.ordemservico.reparoadicional.ReparoAdicional;

public interface RecusarReparoAdicionalUseCase {
    ReparoAdicional execute(Long reparoAdicionalId, String motivo);
}
