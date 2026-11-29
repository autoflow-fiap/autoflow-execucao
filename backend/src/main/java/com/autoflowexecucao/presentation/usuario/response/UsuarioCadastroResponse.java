package com.autoflowexecucao.presentation.usuario.response;

import com.autoflowexecucao.domain.usuario.RoleEnum;

public record UsuarioCadastroResponse(
        Long id,
        String nome,
        String email,
        RoleEnum role) {
}
