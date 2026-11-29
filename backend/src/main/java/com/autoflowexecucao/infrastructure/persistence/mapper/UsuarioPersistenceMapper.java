package com.autoflowexecucao.infrastructure.persistence.mapper;

import com.autoflowexecucao.domain.usuario.Usuario;
import com.autoflowexecucao.infrastructure.persistence.entity.usuario.UsuarioEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UsuarioPersistenceMapper {

    Usuario toDomain(UsuarioEntity entity);

    UsuarioEntity toEntity(Usuario usuario);
}
