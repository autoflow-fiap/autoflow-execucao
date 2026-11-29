package com.autoflowexecucao.application.port.in.ordemservico.reparoadicional;

import com.autoflowexecucao.domain.ordemservico.OrdemServico;

public interface AprovarReparoAdicionalUseCase {
    OrdemServico execute(Long reparoAdicionalId);
}
