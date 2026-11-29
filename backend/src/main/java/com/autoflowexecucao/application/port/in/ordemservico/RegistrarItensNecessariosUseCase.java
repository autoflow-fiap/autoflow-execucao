package com.autoflowexecucao.application.port.in.ordemservico;

import com.autoflowexecucao.domain.ordemservico.ItemNecessario;
import com.autoflowexecucao.domain.ordemservico.OrdemServico;

import java.util.List;

public interface RegistrarItensNecessariosUseCase {
    OrdemServico execute(
            String numeroOs,
            Long servicoId,
            String emailUsuarioLogado,
            List<ItemNecessario> itensNecessarios);
}
