package com.autoflowexecucao.infrastructure.persistence.mapper;

import com.autoflowexecucao.domain.usuario.Usuario;
import com.autoflowexecucao.infrastructure.persistence.entity.usuario.UsuarioEntity;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-11-29T00:42:53-0300",
    comments = "version: 1.6.3, compiler: javac, environment: Java 22.0.2 (Oracle Corporation)"
)
@Component
public class UsuarioPersistenceMapperImpl implements UsuarioPersistenceMapper {

    @Override
    public Usuario toDomain(UsuarioEntity entity) {
        if ( entity == null ) {
            return null;
        }

        Usuario usuario = new Usuario();

        usuario.setId( entity.getId() );
        usuario.setNome( entity.getNome() );
        usuario.setEmail( entity.getEmail() );
        usuario.setSenha( entity.getSenha() );
        usuario.setRole( entity.getRole() );
        usuario.setCpfCnpj( entity.getCpfCnpj() );

        return usuario;
    }

    @Override
    public UsuarioEntity toEntity(Usuario usuario) {
        if ( usuario == null ) {
            return null;
        }

        UsuarioEntity usuarioEntity = new UsuarioEntity();

        usuarioEntity.setId( usuario.getId() );
        usuarioEntity.setNome( usuario.getNome() );
        usuarioEntity.setEmail( usuario.getEmail() );
        usuarioEntity.setCpfCnpj( usuario.getCpfCnpj() );
        usuarioEntity.setSenha( usuario.getSenha() );
        usuarioEntity.setRole( usuario.getRole() );

        return usuarioEntity;
    }
}
