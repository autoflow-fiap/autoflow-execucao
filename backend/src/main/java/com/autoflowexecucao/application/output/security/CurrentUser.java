package com.autoflowexecucao.application.output.security;

import com.autoflowexecucao.domain.usuario.RoleEnum;

public record CurrentUser(String email, RoleEnum role) {

    public boolean hasRole(RoleEnum expectedRole) {
        return expectedRole.equals(role);
    }
}
