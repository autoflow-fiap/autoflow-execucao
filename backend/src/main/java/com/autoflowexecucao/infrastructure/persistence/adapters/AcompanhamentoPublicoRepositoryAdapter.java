package com.autoflowexecucao.infrastructure.persistence.adapters;

import com.autoflowexecucao.application.exception.OrdemServicoNaoEncontradaException;
import com.autoflowexecucao.application.gateway.AcompanhamentoPublicoGateway;
import com.autoflowexecucao.domain.orcamento.StatusOrcamento;
import com.autoflowexecucao.domain.ordemservico.OrdemServico;
import com.autoflowexecucao.domain.ordemservico.acompanhamento.AcessoAcompanhamento;
import com.autoflowexecucao.infrastructure.persistence.entity.orcamento.OrcamentoPersistenceEntity;
import com.autoflowexecucao.infrastructure.persistence.entity.ordemservico.OrdemServicoEntity;
import com.autoflowexecucao.infrastructure.persistence.mapper.ordemservico.OrdemServicoPersistenceMapper;
import com.autoflowexecucao.infrastructure.persistence.repository.OrcamentoRepository;
import com.autoflowexecucao.infrastructure.persistence.repository.OrdemServicoRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class AcompanhamentoPublicoRepositoryAdapter
        implements AcompanhamentoPublicoGateway {

    private final OrdemServicoRepository repository;
    private final OrcamentoRepository orcamentoRepository;
    private final OrdemServicoPersistenceMapper ordemServicoMapper;

    @Override
    @Transactional
    public void salvar(
            Long ordemServicoId,
            AcessoAcompanhamento acesso
    ) {
        OrdemServicoEntity ordemServicoEntity = repository
                .findById(ordemServicoId)
                .orElseThrow(
                        () -> new OrdemServicoNaoEncontradaException(
                                ordemServicoId
                        )
                );
        OrdemServico ordemServico = ordemServicoMapper.toDomain(ordemServicoEntity);
        ordemServico.configurarAcompanhamentoPublico(
                acesso.tokenHash(),
                acesso.criadoEm(),
                acesso.expiraEm()
        );

        repository.save(ordemServicoMapper.toEntity(ordemServico));
    }

    @Override
    @Transactional
    public Optional<DadosAcompanhamentoPublico>
    buscarPorTokenHash(String tokenHash) {
        return repository
                .findByAcompanhamentoTokenHash(tokenHash)
                .map(this::toDados);
    }

    private DadosAcompanhamentoPublico toDados(
            OrdemServicoEntity ordemServicoEntity
    ) {
        OrdemServico ordemServico = ordemServicoMapper.toDomain(ordemServicoEntity);
        AcessoAcompanhamento acesso =
                new AcessoAcompanhamento(
                        ordemServico.getAcompanhamentoTokenHash(),
                        ordemServico.getAcompanhamentoTokenCriadoEm(),
                        ordemServico.getAcompanhamentoTokenExpiraEm(),
                        ordemServico.getAcompanhamentoTokenRevogadoEm()
                );

        return new DadosAcompanhamentoPublico(
                ordemServico.getNumeroOs(),
                ordemServico.getStatus(),
                ordemServico.getDataAbertura(),
                ordemServico.getExecucaoIniciadaEm(),
                ordemServico.getFinalizadaEm(),
                ordemServico.getEntregueEm(),
                orcamentoRepository.findTopByNumeroOsOrderByVersaoDesc(ordemServico.getNumeroOs())
                        .filter(orcamento -> orcamento.getStatus() == StatusOrcamento.DISPONIVEL)
                        .map(OrcamentoPersistenceEntity::getId)
                        .orElse(null),
                acesso
        );
    }
}
