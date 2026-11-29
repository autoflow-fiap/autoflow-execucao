package com.autoflowexecucao.presentation.ordemservico.request;

import java.util.List;

public record IncluirOrdemServicoRequest(List<ServicoSolicitadoRequest> servicosSolicitados) {
}
