package com.autoflowexecucao.application.usecases.usuario;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.gateway.CurrentUserGateway;
import com.autoflowexecucao.application.input.usuario.RegistroInput;
import com.autoflowexecucao.application.output.security.CurrentUser;
import com.autoflowexecucao.application.output.usuario.UsuarioOutput;
import com.autoflowexecucao.application.port.in.usuario.CadastrarStaffUseCase;
import com.autoflowexecucao.application.port.in.usuario.CadastrarUsuarioUseCase;
import com.autoflowexecucao.application.transaction.TransactionalUseCase;
import com.autoflowexecucao.domain.usuario.RoleEnum;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class CadastrarStaffUseCaseImpl implements CadastrarStaffUseCase {

    private final CadastrarUsuarioUseCase cadastrarUsuarioUseCase;
    private final CurrentUserGateway currentUserGateway;

    @TransactionalUseCase
    @Override
    public UsuarioOutput execute(RegistroInput request) {
        CurrentUser caller = currentUserGateway.getCurrentUser()
                .orElseThrow(() -> ApplicationException.unauthorized(
                        "Usuário não autenticado"
                ));

        RoleEnum callerRole = caller.role();

        if (RoleEnum.ATENDENTE.equals(callerRole)
                && (RoleEnum.ADMIN.equals(request.role())
                || RoleEnum.MECANICO.equals(request.role()))) {

            throw ApplicationException.forbidden(
                    "Atendente não pode cadastrar usuários com esta função");
        }

        return cadastrarUsuarioUseCase.execute(request);
    }
}
