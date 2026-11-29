package com.autoflowexecucao.application.port.in.usuario;

import com.autoflowexecucao.application.input.usuario.RegistroInput;
import com.autoflowexecucao.application.output.cliente.ClienteOutput;
import com.autoflowexecucao.domain.usuario.Usuario;

public interface CadastrarClienteUseCase {
    ClienteOutput execute(RegistroInput request, Usuario usuario);
}
