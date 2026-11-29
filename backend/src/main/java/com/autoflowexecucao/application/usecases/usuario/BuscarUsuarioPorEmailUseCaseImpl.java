package com.autoflowexecucao.application.usecases.usuario;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.gateway.UsuarioGateway;
import com.autoflowexecucao.application.port.in.usuario.BuscarUsuarioPorEmailUseCase;
import com.autoflowexecucao.domain.usuario.Usuario;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class BuscarUsuarioPorEmailUseCaseImpl implements BuscarUsuarioPorEmailUseCase {

    private final UsuarioGateway usuarioGateway;

    @Override
    public Usuario execute(String email) {

        return usuarioGateway.findByEmail(email)
                .orElseThrow(() -> ApplicationException.notFound(
                        "Usuário autenticado não encontrado."));
    }
}
