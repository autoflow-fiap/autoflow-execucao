package com.autoflowexecucao.application.security;

import com.autoflowexecucao.application.exception.ClienteAutenticadoNaoEncontradoException;
import com.autoflowexecucao.application.exception.UsuarioNaoAutenticadoException;
import com.autoflowexecucao.application.gateway.CurrentUserGateway;
import com.autoflowexecucao.application.gateway.VeiculoClienteGateway;
import com.autoflowexecucao.application.output.security.CurrentUser;
import com.autoflowexecucao.domain.usuario.RoleEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ClienteAutenticadoService {

    private final CurrentUserGateway currentUserGateway;
    private final VeiculoClienteGateway clienteGateway;

    public Optional<Long> getClienteId() {
        CurrentUser currentUser = currentUserGateway.getCurrentUser()
                .orElseThrow(() -> new UsuarioNaoAutenticadoException(
                        "Usuário não autenticado"));

        if (!currentUser.hasRole(RoleEnum.CLIENTE)) {
            return Optional.empty();
        }

        Long clienteId = clienteGateway.findIdByUsuarioEmail(currentUser.email())
                .orElseThrow(() -> new ClienteAutenticadoNaoEncontradoException(
                        "Cliente não encontrado para o usuário autenticado"));

        return Optional.of(clienteId);
    }
}
