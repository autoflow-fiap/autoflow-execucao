package com.autoflowexecucao.application.usecases.ordemservico;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.gateway.OrdemServicoGateway;
import com.autoflowexecucao.application.gateway.UsuarioGateway;
import com.autoflowexecucao.application.policy.OrdemServicoAccessPolicy;
import com.autoflowexecucao.application.port.in.ordemservico.IniciarDiagnosticoUseCase;
import com.autoflowexecucao.application.transaction.TransactionalUseCase;
import com.autoflowexecucao.domain.ordemservico.OrdemServico;
import com.autoflowexecucao.domain.usuario.RoleEnum;
import com.autoflowexecucao.domain.usuario.Usuario;
import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.LocalDateTime;


@RequiredArgsConstructor
public class IniciarDiagnosticoUseCaseImpl implements IniciarDiagnosticoUseCase {
    private final OrdemServicoGateway ordemServicoGateway;
    private final UsuarioGateway usuarioGateway;
    private final RegistrarHistoricoStatusOsService registrarHistoricoStatusOs;
    private final OrdemServicoAccessPolicy accessPolicy;
    private final Clock clock;

    @TransactionalUseCase
    @Override
    public OrdemServico execute(String numeroOs, String emailUsuarioLogado) {
        OrdemServico ordemServico = buscar(numeroOs);
        Usuario usuario = usuarioGateway.findByEmail(emailUsuarioLogado)
                .orElseThrow(() -> ApplicationException.notFound("Usuário autenticado não encontrado."));
        if (!RoleEnum.ADMIN.equals(usuario.getRole())) {
            accessPolicy.validarPodeAlterarDiagnostico(ordemServico, usuario);
        }
        ordemServico.iniciarDiagnostico(LocalDateTime.now(clock));
        OrdemServico salva = ordemServicoGateway.save(ordemServico);
        registrarHistoricoStatusOs.registrar(salva);
        return salva;
    }

    private OrdemServico buscar(String numeroOs) {
        return ordemServicoGateway.findByNumeroOs(numeroOs)
                .orElseThrow(() -> ApplicationException.notFound("Ordem de serviço não encontrada."));
    }
}
