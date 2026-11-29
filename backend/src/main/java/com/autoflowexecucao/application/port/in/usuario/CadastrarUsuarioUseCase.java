package com.autoflowexecucao.application.port.in.usuario;

import com.autoflowexecucao.application.input.usuario.RegistroInput;
import com.autoflowexecucao.application.output.usuario.UsuarioOutput;

public interface CadastrarUsuarioUseCase {
    UsuarioOutput execute(RegistroInput request);
}
