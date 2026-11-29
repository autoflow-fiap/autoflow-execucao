package com.autoflowexecucao.presentation.usuario.response;

import com.autoflowexecucao.domain.usuario.RoleEnum;


public record UsuarioResponse(Long id,
                              String nome,
                              String email,
                              RoleEnum role) {
}
