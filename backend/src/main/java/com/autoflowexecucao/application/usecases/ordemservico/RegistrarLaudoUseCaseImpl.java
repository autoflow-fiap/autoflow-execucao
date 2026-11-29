package com.autoflowexecucao.application.usecases.ordemservico;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.gateway.OrdemServicoGateway;
import com.autoflowexecucao.application.gateway.UsuarioGateway;
import com.autoflowexecucao.application.policy.OrdemServicoAccessPolicy;
import com.autoflowexecucao.application.port.in.ordemservico.RegistrarLaudoUseCase;
import com.autoflowexecucao.application.transaction.TransactionalUseCase;
import com.autoflowexecucao.domain.ordemservico.OrdemServico;
import com.autoflowexecucao.domain.usuario.Usuario;
import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.LocalDateTime;


@RequiredArgsConstructor
public class RegistrarLaudoUseCaseImpl implements RegistrarLaudoUseCase {
    private final OrdemServicoGateway ordemServicoGateway;
    private final UsuarioGateway usuarioGateway;
    private final OrdemServicoAccessPolicy accessPolicy;
    private final Clock clock;

    @TransactionalUseCase
    @Override
    public OrdemServico execute(String numeroOs, String emailUsuarioLogado, String laudo) {
        OrdemServico ordemServico = ordemServicoGateway.findByNumeroOs(numeroOs)
                .orElseThrow(() -> ApplicationException.notFound("Ordem de serviço não encontrada."));
        Usuario usuario = usuarioGateway.findByEmail(emailUsuarioLogado)
                .orElseThrow(() -> ApplicationException.notFound("Usuário autenticado não encontrado."));
        accessPolicy.validarPodeAlterarDiagnostico(ordemServico, usuario);
        ordemServico.registrarLaudo(laudo, LocalDateTime.now(clock));
        return ordemServicoGateway.save(ordemServico);
    }
}
