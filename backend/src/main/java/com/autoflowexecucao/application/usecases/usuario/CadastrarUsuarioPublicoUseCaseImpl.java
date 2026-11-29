package com.autoflowexecucao.application.usecases.usuario;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.input.usuario.RegistroInput;
import com.autoflowexecucao.application.output.usuario.UsuarioOutput;
import com.autoflowexecucao.application.port.in.usuario.CadastrarUsuarioPublicoUseCase;
import com.autoflowexecucao.application.port.in.usuario.CadastrarUsuarioUseCase;
import com.autoflowexecucao.domain.usuario.RoleEnum;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class CadastrarUsuarioPublicoUseCaseImpl implements CadastrarUsuarioPublicoUseCase {

    private final CadastrarUsuarioUseCase cadastrarUsuarioUseCase;

    @Override
    public UsuarioOutput execute(RegistroInput input) {
        if (!RoleEnum.CLIENTE.equals(input.role())) {
            throw ApplicationException.forbidden("Cadastro público permite apenas a role CLIENTE");
        }

        return cadastrarUsuarioUseCase.execute(input);
    }
}
