package com.autoflowexecucao.application.usecases.usuario;

import com.autoflowexecucao.application.gateway.UsuarioGateway;
import com.autoflowexecucao.application.mapper.UsuarioApplicationMapper;
import com.autoflowexecucao.application.output.usuario.UsuarioOutput;
import com.autoflowexecucao.application.port.in.usuario.ListarUsuariosUseCase;
import lombok.RequiredArgsConstructor;

import java.util.List;


@RequiredArgsConstructor
public class ListarUsuariosUseCaseImpl implements ListarUsuariosUseCase {

    private final UsuarioGateway usuarioGateway;
    private final UsuarioApplicationMapper usuarioMapper;

    @Override
    public List<UsuarioOutput> execute() {

        return usuarioMapper.toOutput(
                usuarioGateway.findAll()
        );
    }
}
