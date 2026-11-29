package com.autoflowexecucao.application.policy;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.domain.ordemservico.Diagnostico;
import com.autoflowexecucao.domain.ordemservico.OrdemServico;
import com.autoflowexecucao.domain.usuario.RoleEnum;
import com.autoflowexecucao.domain.usuario.Usuario;
import org.springframework.stereotype.Component;

@Component
public class OrdemServicoAccessPolicy {
    public void validarPodeAlterarDiagnostico(OrdemServico ordemServico, Usuario usuario) {
        if (RoleEnum.ADMIN.equals(usuario.getRole())) return;
        Diagnostico diagnostico = ordemServico.getDiagnostico();
        if (diagnostico == null || diagnostico.getMecanico() == null) {
            throw ApplicationException.badRequest(
                    "A ordem de serviço ainda não possui mecânico atribuído.");
        }
        if (!diagnostico.getMecanico().getId().equals(usuario.getId())) {
            throw ApplicationException.forbidden(
                    "Somente o mecânico atribuído pode alterar o diagnóstico.");
        }
    }
}
