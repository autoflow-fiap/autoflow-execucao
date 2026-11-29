package com.autoflowexecucao.application.usecases.ordemservico;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.application.gateway.OrdemServicoGateway;
import com.autoflowexecucao.application.gateway.UsuarioGateway;
import com.autoflowexecucao.application.policy.OrdemServicoAccessPolicy;
import com.autoflowexecucao.application.port.in.ordemservico.RegistrarItensNecessariosUseCase;
import com.autoflowexecucao.application.port.in.pecainsumo.ConsultarDisponibilidadeEstoqueUseCase;
import com.autoflowexecucao.application.transaction.TransactionalUseCase;
import com.autoflowexecucao.domain.ordemservico.ItemNecessario;
import com.autoflowexecucao.domain.ordemservico.OrdemServico;
import com.autoflowexecucao.domain.ordemservico.ServicoSolicitado;
import com.autoflowexecucao.domain.ordemservico.StatusOrdemServico;
import com.autoflowexecucao.domain.usuario.RoleEnum;
import com.autoflowexecucao.domain.usuario.Usuario;
import lombok.RequiredArgsConstructor;

import java.util.List;


@RequiredArgsConstructor
public class RegistrarItensNecessariosUseCaseImpl implements RegistrarItensNecessariosUseCase {
    private final OrdemServicoGateway ordemServicoGateway;
    private final UsuarioGateway usuarioGateway;
    private final OrdemServicoAccessPolicy accessPolicy;
    private final ConsultarDisponibilidadeEstoqueUseCase disponibilidadeEstoque;

    @TransactionalUseCase
    @Override
    public OrdemServico execute(String numeroOs, Long servicoId, String emailUsuarioLogado,
                                List<ItemNecessario> itensNecessarios) {
        OrdemServico ordemServico = ordemServicoGateway.findByNumeroOs(numeroOs)
                .orElseThrow(() -> ApplicationException.notFound("Ordem de serviço não encontrada."));
        Usuario usuario = usuarioGateway.findByEmail(emailUsuarioLogado)
                .orElseThrow(() -> ApplicationException.notFound("Usuário autenticado não encontrado."));
        if (!RoleEnum.ADMIN.equals(usuario.getRole())) {
            accessPolicy.validarPodeAlterarDiagnostico(ordemServico, usuario);
        }
        ServicoSolicitado servico = ordemServico.buscarServicoSolicitado(servicoId);
        if (!StatusOrdemServico.EM_DIAGNOSTICO.equals(ordemServico.getStatus())) {
            throw ApplicationException.badRequest(
                    "Só é possível incluir peças e insumos enquanto o serviço está em diagnóstico.");
        }
        servico.registrarItensNecessarios(disponibilidadeEstoque.execute(itensNecessarios));
        return ordemServicoGateway.save(ordemServico);
    }
}
