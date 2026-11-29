package com.autoflowexecucao.application.port.in.ordemservico.reparoadicional;

import com.autoflowexecucao.application.input.ordemservico.reparoadicional.CriarReparoAdicionalCommand;
import com.autoflowexecucao.application.output.ordemservico.reparoadicional.CriarReparoAdicionalOutput;

public interface CriarReparoAdicionalUseCase {
    CriarReparoAdicionalOutput execute(CriarReparoAdicionalCommand command);
}
