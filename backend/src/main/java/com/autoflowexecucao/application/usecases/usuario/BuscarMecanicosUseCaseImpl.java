package com.autoflowexecucao.application.usecases.usuario;

import com.autoflowexecucao.application.gateway.UsuarioGateway;
import com.autoflowexecucao.application.mapper.UsuarioApplicationMapper;
import com.autoflowexecucao.application.output.usuario.UsuarioOutput;
import com.autoflowexecucao.application.port.in.usuario.BuscarMecanicosUseCase;
import com.autoflowexecucao.domain.usuario.RoleEnum;
import lombok.RequiredArgsConstructor;

import java.util.List;


@RequiredArgsConstructor
public class BuscarMecanicosUseCaseImpl implements BuscarMecanicosUseCase {

    private final UsuarioGateway usuarioGateway;
    private final UsuarioApplicationMapper usuarioMapper;

    @Override
    public List<UsuarioOutput> execute() {

        return usuarioMapper.toOutput(
                usuarioGateway.findByRole(RoleEnum.MECANICO)
        );
    }
}
