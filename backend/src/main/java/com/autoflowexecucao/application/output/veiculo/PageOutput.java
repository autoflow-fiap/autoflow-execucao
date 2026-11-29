package com.autoflowexecucao.application.output.veiculo;

import java.util.List;

public record PageOutput<T>(
        List<T> content,
        int page,
        int size,
        long totalElements
) {
}
