package com.autoflowexecucao.application.port.in.usuario;

import com.autoflowexecucao.domain.usuario.Usuario;

public interface BuscarMecanicoPorIdUseCase {
    Usuario execute(Long mecanicoId);
}
