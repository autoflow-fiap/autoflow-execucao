package com.autoflowexecucao.application.gateway;

import com.autoflowexecucao.domain.ordemservico.reparoadicional.ReparoAdicional;

import java.util.Optional;

public interface ReparoAdicionalGateway {

    ReparoAdicional save(ReparoAdicional reparoAdicional);

    Optional<ReparoAdicional> findById(Long id);

    Optional<ReparoAdicional> findByIdForUpdate(Long id);

    Optional<ReparoAdicional> findByOrcamentoId(Long orcamentoId);
}
