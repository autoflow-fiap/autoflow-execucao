package com.autoflowexecucao.infrastructure.persistence.repository;

import com.autoflowexecucao.infrastructure.persistence.entity.notificacao.NotificacaoPersistenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificacaoRepository extends JpaRepository<NotificacaoPersistenceEntity, Long> {
}
