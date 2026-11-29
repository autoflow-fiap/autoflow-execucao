package com.autoflowexecucao.presentation.pecainsumo;

import com.autoflowexecucao.application.input.pecainsumo.PecaInsumoInput;
import com.autoflowexecucao.application.output.pecainsumo.PecaInsumoOutput;
import com.autoflowexecucao.domain.pecainsumo.CategoriaPecaInsumo;
import com.autoflowexecucao.presentation.pecainsumo.request.PecaInsumoRequest;
import com.autoflowexecucao.presentation.pecainsumo.response.PecaInsumoResponse;
import java.math.BigDecimal;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-11-29T00:42:54-0300",
    comments = "version: 1.6.3, compiler: javac, environment: Java 22.0.2 (Oracle Corporation)"
)
@Component
public class PecaInsumoControllerMapperImpl implements PecaInsumoControllerMapper {

    @Override
    public PecaInsumoInput toInput(PecaInsumoRequest request) {
        if ( request == null ) {
            return null;
        }

        String nome = null;
        BigDecimal valor = null;
        int quantidade = 0;
        CategoriaPecaInsumo tipo = null;

        nome = request.nome();
        valor = request.valor();
        quantidade = request.quantidade();
        tipo = request.tipo();

        PecaInsumoInput pecaInsumoInput = new PecaInsumoInput( nome, valor, quantidade, tipo );

        return pecaInsumoInput;
    }

    @Override
    public PecaInsumoResponse toResponse(PecaInsumoOutput output) {
        if ( output == null ) {
            return null;
        }

        Long id = null;
        String nome = null;
        BigDecimal valor = null;
        int quantidade = 0;
        CategoriaPecaInsumo tipo = null;

        id = output.id();
        nome = output.nome();
        valor = output.valor();
        quantidade = output.quantidade();
        tipo = output.tipo();

        PecaInsumoResponse pecaInsumoResponse = new PecaInsumoResponse( id, nome, valor, quantidade, tipo );

        return pecaInsumoResponse;
    }
}
