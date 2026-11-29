package com.autoflowexecucao.application.usecases.usuario;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.gateway.UsuarioGateway;
import com.autoflowexecucao.application.port.in.usuario.BuscarMecanicoPorIdUseCase;
import com.autoflowexecucao.domain.usuario.RoleEnum;
import com.autoflowexecucao.domain.usuario.Usuario;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class BuscarMecanicoPorIdUseCaseImpl implements BuscarMecanicoPorIdUseCase {

    private final UsuarioGateway usuarioGateway;

    @Override
    public Usuario execute(Long mecanicoId) {

        Usuario usuario = usuarioGateway.findById(mecanicoId)
                .orElseThrow(() -> ApplicationException.notFound(
                        "Mecânico não encontrado."));

        if (!RoleEnum.MECANICO.equals(usuario.getRole())) {
            throw ApplicationException.badRequest(
                    "Usuário informado não é um mecânico."
            );
        }

        return usuario;
    }
}
