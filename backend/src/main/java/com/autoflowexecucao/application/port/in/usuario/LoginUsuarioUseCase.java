package com.autoflowexecucao.application.port.in.usuario;

import com.autoflowexecucao.application.input.usuario.LoginInput;
import com.autoflowexecucao.application.output.usuario.LoginOutput;

public interface LoginUsuarioUseCase {
    LoginOutput execute(LoginInput input);
}
