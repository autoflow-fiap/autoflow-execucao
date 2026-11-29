package com.autoflowexecucao.application.usecases.ordemservico;

import com.autoflowexecucao.application.exception.UsuarioNaoEncontradoException;
import com.autoflowexecucao.application.gateway.OrdemServicoGateway;
import com.autoflowexecucao.application.gateway.UsuarioGateway;
import com.autoflowexecucao.application.input.PageQuery;
import com.autoflowexecucao.application.input.ordemservico.OrdemServicoFiltroInput;
import com.autoflowexecucao.application.output.PageResult;
import com.autoflowexecucao.application.port.in.ordemservico.ListarOrdensServicoUseCase;
import com.autoflowexecucao.domain.ordemservico.OrdemServico;
import com.autoflowexecucao.domain.usuario.RoleEnum;
import com.autoflowexecucao.domain.usuario.Usuario;
import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
public class ListarOrdensServicoUseCaseImpl implements ListarOrdensServicoUseCase {

    private final OrdemServicoGateway ordemServicoGateway;
    private final UsuarioGateway usuarioGateway;

    @Override
    public PageResult<OrdemServico> execute(
            OrdemServicoFiltroInput filtro,
            PageQuery pageQuery,
            String emailUsuarioLogado
    ) {
        Usuario usuario = usuarioGateway.findByEmail(emailUsuarioLogado)
                .orElseThrow(UsuarioNaoEncontradoException::new);
        String emailMecanico = RoleEnum.MECANICO.equals(usuario.getRole())
                ? emailUsuarioLogado
                : null;
        return ordemServicoGateway.findAll(filtro, emailMecanico, pageQuery);
    }
}
