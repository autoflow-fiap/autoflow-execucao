package com.autoflowexecucao.application.port.in.usuario;

import com.autoflowexecucao.domain.usuario.Usuario;

public interface BuscarUsuarioPorEmailUseCase {
    Usuario execute(String email);
}
