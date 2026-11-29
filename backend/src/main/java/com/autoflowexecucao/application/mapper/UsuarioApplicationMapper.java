package com.autoflowexecucao.application.mapper;

import com.autoflowexecucao.application.output.usuario.UsuarioOutput;
import com.autoflowexecucao.domain.usuario.Usuario;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper
public interface UsuarioApplicationMapper {
    List<UsuarioOutput> toOutput(List<Usuario> usuarios);

    UsuarioOutput toOutput(Usuario usuario);
}
