package com.autoflowexecucao.presentation.usuario;

import com.autoflowexecucao.application.input.usuario.RegistroInput;
import com.autoflowexecucao.application.output.usuario.UsuarioOutput;
import com.autoflowexecucao.presentation.usuario.request.RegistroRequest;
import com.autoflowexecucao.presentation.usuario.response.UsuarioCadastroResponse;
import com.autoflowexecucao.presentation.usuario.response.UsuarioResponse;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface UsuarioControllerMapper {
    RegistroInput toInput(RegistroRequest request);

    UsuarioResponse toResponse(UsuarioOutput output);

    List<UsuarioResponse> toResponse(List<UsuarioOutput> outputs);

    UsuarioCadastroResponse toCadastroResponse(UsuarioOutput output);
}
