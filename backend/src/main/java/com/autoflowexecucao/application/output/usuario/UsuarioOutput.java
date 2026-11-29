package com.autoflowexecucao.application.output.usuario;

import com.autoflowexecucao.domain.usuario.RoleEnum;
import lombok.Builder;

@Builder
public record UsuarioOutput(Long id,
                            String nome,
                            String email,
                            String cpfCnpj,
                            RoleEnum role) {
}
