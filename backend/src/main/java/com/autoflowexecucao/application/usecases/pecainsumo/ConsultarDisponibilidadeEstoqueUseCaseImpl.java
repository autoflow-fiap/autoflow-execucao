package com.autoflowexecucao.application.usecases.pecainsumo;

import com.autoflowexecucao.application.exception.EstoqueItemNaoEncontradoException;
import com.autoflowexecucao.application.gateway.EstoqueGateway;
import com.autoflowexecucao.application.output.pecainsumo.EstoqueItemOutput;
import com.autoflowexecucao.application.port.in.pecainsumo.ConsultarDisponibilidadeEstoqueUseCase;
import com.autoflowexecucao.domain.ordemservico.ItemNecessario;
import com.autoflowexecucao.domain.ordemservico.MotivoPendenciaItem;
import com.autoflowexecucao.domain.ordemservico.SituacaoEstoque;
import com.autoflowexecucao.domain.ordemservico.StatusItemNecessario;
import com.autoflowexecucao.domain.pecainsumo.EstoqueDisponibilidade;
import com.autoflowexecucao.domain.pecainsumo.EstoquePolicy;
import lombok.RequiredArgsConstructor;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;


@RequiredArgsConstructor
public class ConsultarDisponibilidadeEstoqueUseCaseImpl implements ConsultarDisponibilidadeEstoqueUseCase {

    private final EstoqueGateway estoqueGateway;

    @Override
    public List<ItemNecessario> execute(List<ItemNecessario> itensNecessarios) {
        if (itensNecessarios == null || itensNecessarios.isEmpty()) {
            return Collections.emptyList();
        }

        validarItens(itensNecessarios);
        List<Long> ids = itensNecessarios.stream()
                .map(ItemNecessario::getPecaInsumoId)
                .distinct()
                .toList();
        List<EstoqueItemOutput> itensEstoque = estoqueGateway.findAllById(ids);

        Map<Long, EstoqueItemOutput> estoquePorId = itensEstoque.stream()
                .collect(Collectors.toMap(EstoqueItemOutput::id,
                        Function.identity()));

        return itensNecessarios.stream()
                .map(itemSolicitado -> {
                    EstoqueItemOutput estoque = estoquePorId.get(itemSolicitado.getPecaInsumoId());
                    if (estoque == null) {
                        throw new EstoqueItemNaoEncontradoException(
                                "Peça/Insumo não encontrado com o ID: "
                                        + itemSolicitado.getPecaInsumoId()
                        );
                    }
                    validarQuantidadeSolicitada(itemSolicitado);
                    EstoqueDisponibilidade disponibilidade = EstoquePolicy.classificar(
                            estoque.quantidade(),
                            itemSolicitado.getQuantidade()
                    );

                    StatusItemNecessario status = disponibilidade.disponivel()
                            ? StatusItemNecessario.DISPONIVEL
                            : StatusItemNecessario.PENDENTE;

                    MotivoPendenciaItem motivoPendencia = disponibilidade.disponivel()
                            ? null
                            : MotivoPendenciaItem.ESTOQUE_INSUFICIENTE;

                    return ItemNecessario.criar(
                            estoque.id(),
                            estoque.nome(),
                            estoque.tipo(),
                            estoque.valor(),
                            itemSolicitado.getQuantidade(),
                            status,
                            new SituacaoEstoque(
                                    disponibilidade.quantidadeDisponivel(),
                                    motivoPendencia
                            )
                    );
                }).toList();
    }

    private void validarQuantidadeSolicitada(ItemNecessario item) {
        if (item.getQuantidade() <= 0) {
            throw new IllegalArgumentException("Quantidade do item deve ser maior que zero.");
        }
    }

    private void validarItens(List<ItemNecessario> itens) {
        Set<Long> ids = new HashSet<>();
        itens.forEach(item -> {
            if (item == null || item.getPecaInsumoId() == null || item.getQuantidade() == null) {
                throw new IllegalArgumentException("Item necessario e obrigatorio.");
            }
            if (!ids.add(item.getPecaInsumoId())) {
                throw new IllegalArgumentException(
                        "Peça/Insumo duplicado no mesmo serviço: ID " + item.getPecaInsumoId()
                );
            }
        });
    }
}
