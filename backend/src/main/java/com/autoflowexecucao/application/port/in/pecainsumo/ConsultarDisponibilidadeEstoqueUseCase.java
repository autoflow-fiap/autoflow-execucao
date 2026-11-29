package com.autoflowexecucao.application.port.in.pecainsumo;

import com.autoflowexecucao.domain.ordemservico.ItemNecessario;

import java.util.List;

public interface ConsultarDisponibilidadeEstoqueUseCase {
    List<ItemNecessario> execute(List<ItemNecessario> itensNecessarios);
}
