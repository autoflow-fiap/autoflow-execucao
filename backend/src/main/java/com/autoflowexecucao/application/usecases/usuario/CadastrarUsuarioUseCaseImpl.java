package com.autoflowexecucao.application.usecases.usuario;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.gateway.PasswordGateway;
import com.autoflowexecucao.application.gateway.UsuarioGateway;
import com.autoflowexecucao.application.input.usuario.RegistroInput;
import com.autoflowexecucao.application.output.usuario.UsuarioOutput;
import com.autoflowexecucao.application.port.in.usuario.CadastrarClienteUseCase;
import com.autoflowexecucao.application.port.in.usuario.CadastrarUsuarioUseCase;
import com.autoflowexecucao.application.transaction.TransactionalUseCase;
import com.autoflowexecucao.domain.usuario.RoleEnum;
import com.autoflowexecucao.domain.usuario.Usuario;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class CadastrarUsuarioUseCaseImpl implements CadastrarUsuarioUseCase {

    private final UsuarioGateway usuarioGateway;
    private final PasswordGateway passwordGateway;
    private final CadastrarClienteUseCase cadastrarClienteUseCase;

    @TransactionalUseCase
    @Override
    public UsuarioOutput execute(RegistroInput request) {

        if (usuarioGateway.existsByEmail(request.email())) {
            throw ApplicationException.conflict("Email já cadastrado");
        }

        Usuario usuario = new Usuario();
        usuario.setNome(request.nome());
        usuario.setEmail(request.email());
        usuario.setSenha(passwordGateway.encode(request.senha()));
        usuario.setCpfCnpj(request.cpfCnpj());
        usuario.setRole(request.role());
        usuario = usuarioGateway.save(usuario);

        if (RoleEnum.CLIENTE.equals(request.role())) {
            cadastrarClienteUseCase.execute(request, usuario);
        }

        return new UsuarioOutput(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getCpfCnpj(),
                usuario.getRole()
        );
    }
}
