package com.autoflowexecucao.domain;

import com.autoflowexecucao.application.exception.ApplicationException;

import java.math.BigDecimal;

public class PecaInsumo {
    public enum Tipo { PECA, INSUMO }

    public Long id;
    public String nome;
    public BigDecimal valor;
    /** Quantidade fisica em estoque (inclui o que esta reservado e ainda nao consumido). */
    public int quantidade;
    public int reservado;
    public Tipo tipo;

    public int disponivel() {
        return quantidade - reservado;
    }

    public void reservar(int qtd) {
        if (qtd > disponivel()) {
            throw ApplicationException.conflict("Estoque insuficiente para '" + nome + "': disponivel "
                    + disponivel() + ", necessario " + qtd);
        }
        reservado += qtd;
    }

    public void consumir(int qtd) {
        if (qtd > reservado || qtd > quantidade) {
            throw ApplicationException.conflict("Reserva inconsistente para '" + nome + "'");
        }
        reservado -= qtd;
        quantidade -= qtd;
    }
}
