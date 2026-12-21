package com.autoflowexecucao.presentation.catalogo;

import com.autoflowexecucao.application.service.CatalogoService;
import com.autoflowexecucao.application.service.CatalogoService.Pagina;
import com.autoflowexecucao.domain.Servico;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/servicos")
public class ServicoController {
    private final CatalogoService catalogo;

    public ServicoController(CatalogoService catalogo) {
        this.catalogo = catalogo;
    }

    public record ServicoRequest(@NotBlank String nome, String descricao,
                                 @NotNull @DecimalMin("0.0") BigDecimal valor) {
    }

    public record ServicoAtualizacaoRequest(String nome, String descricao, @DecimalMin("0.0") BigDecimal valor) {
    }

    public record MetricaResponse(Long servicoId, String nomeServico, long quantidadeExecucoes,
                                  double tempoMedioSegundos, double tempoMedioMinutos, double tempoMedioHoras) {
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('MECANICO','ADMIN')")
    public ResponseEntity<Servico> criar(@Valid @RequestBody ServicoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(catalogo.criarServico(request.nome(), request.descricao(), request.valor()));
    }

    @GetMapping("/{id}")
    public Servico buscar(@PathVariable Long id) {
        return catalogo.buscarServico(id);
    }

    @GetMapping
    public Pagina<Servico> listar(@RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "20") int size) {
        return catalogo.listarServicos(page, size);
    }

    @PatchMapping("/{id}/atualizacao")
    @PreAuthorize("hasAnyRole('MECANICO','ADMIN')")
    public Servico atualizar(@PathVariable Long id, @Valid @RequestBody ServicoAtualizacaoRequest request) {
        return catalogo.atualizarServico(id, request.nome(), request.descricao(), request.valor());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> inativar(@PathVariable Long id) {
        catalogo.inativarServico(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/metricas/tempo-medio")
    @PreAuthorize("hasRole('ADMIN')")
    public List<MetricaResponse> metricas() {
        return catalogo.metricas().stream().map(m -> {
            double segundos = m.quantidadeExecucoes == 0 ? 0 : (double) m.somaSegundos / m.quantidadeExecucoes;
            return new MetricaResponse(m.servicoId, m.nomeServico, m.quantidadeExecucoes, segundos,
                    segundos / 60, segundos / 3600);
        }).toList();
    }
}
