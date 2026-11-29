package com.autoflowexecucao.application.usecases.usuario;

import com.autoflowexecucao.application.gateway.AuthenticationGateway;
import com.autoflowexecucao.application.gateway.TokenGateway;
import com.autoflowexecucao.application.gateway.UsuarioGateway;
import com.autoflowexecucao.application.input.usuario.LoginInput;
import com.autoflowexecucao.application.output.usuario.LoginOutput;
import com.autoflowexecucao.application.port.in.usuario.LoginUsuarioUseCase;
import com.autoflowexecucao.domain.usuario.Usuario;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class LoginUsuarioUseCaseImpl implements LoginUsuarioUseCase {

    private final AuthenticationGateway authenticationGateway;
    private final UsuarioGateway usuarioGateway;
    private final TokenGateway tokenGateway;

    @Override
    public LoginOutput execute(LoginInput input) {

        authenticationGateway.authenticate(input.cpfCnpj(), input.senha());

        Usuario usuario = usuarioGateway
                .findByCpfCnpj(input.cpfCnpj())
                .orElseThrow();

        return new LoginOutput(tokenGateway.generateToken(
                usuario.getCpfCnpj(),
                usuario.getRole().name()
        ));
    }
}
