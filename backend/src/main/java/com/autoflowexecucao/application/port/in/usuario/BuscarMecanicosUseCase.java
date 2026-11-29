package com.autoflowexecucao.application.port.in.usuario;

import com.autoflowexecucao.application.output.usuario.UsuarioOutput;

import java.util.List;

public interface BuscarMecanicosUseCase {
    List<UsuarioOutput> execute();
}
