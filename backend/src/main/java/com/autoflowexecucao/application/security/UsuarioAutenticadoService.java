package com.autoflowexecucao.application.security;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.gateway.CurrentUserGateway;
import com.autoflowexecucao.application.output.security.CurrentUser;
import com.autoflowexecucao.domain.usuario.RoleEnum;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class UsuarioAutenticadoService {

    private final CurrentUserGateway currentUserGateway;

    public Optional<CurrentUser> getCurrentUser() {
        return currentUserGateway.getCurrentUser();
    }

    public String getEmail() {
        return getRequiredUser().email();
    }

    public boolean isCliente() {
        return hasRole(RoleEnum.CLIENTE);
    }

    public boolean isAdministrador() {
        return hasRole(RoleEnum.ADMIN);
    }

    private boolean hasRole(RoleEnum role) {
        return getCurrentUser()
                .map(user -> user.hasRole(role))
                .orElse(false);
    }

    private CurrentUser getRequiredUser() {
        return getCurrentUser().orElseThrow(() -> ApplicationException.unauthorized(
                "Usuário não autenticado"
        ));
    }
}
