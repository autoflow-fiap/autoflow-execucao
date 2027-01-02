package com.autoflowexecucao.presentation.execucao;

import com.autoflowexecucao.application.service.ConclusaoDiagnosticoService;
import com.autoflowexecucao.application.service.ExecucaoService.Ator;
import com.autoflowexecucao.domain.OrdemExecucao;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Expõe a conclusão do diagnóstico após validar autorização e persiste o evento na Outbox. */
@RestController
@RequestMapping("/api/v1/orders/{osId}/diagnosis")
public class DiagnosticoController {
    private final ConclusaoDiagnosticoService service;

    public DiagnosticoController(ConclusaoDiagnosticoService service) {
        this.service = service;
    }

    public record TrabalhoProposto(
            @NotNull UUID catalogItemId,
            @NotBlank String descriptionSnapshot,
            @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal quantity,
            @NotBlank @Pattern(regexp = "^\\d+\\.\\d{2}$") String referenceUnitAmount,
            @NotBlank @Pattern(regexp = "^[A-Z]{3}$") String currency) {
    }

    public record ConcluirRequest(@NotNull UUID diagnosisId, @NotBlank @Size(max = 5000) String findings,
                                  @NotEmpty List<@Valid TrabalhoProposto> proposedWork) {
    }

    public record DiagnosisView(UUID diagnosisId, UUID osId, UUID branchId, int revision,
                                String status, String findings, java.time.Instant completedAt) {
    }

    @PostMapping("/completions")
    @PreAuthorize("hasAnyRole('MECANICO','ADMIN')")
    public ResponseEntity<DiagnosisView> concluir(@PathVariable UUID osId,
                                  @RequestHeader("X-Branch-Id") UUID filialId,
                                  @RequestHeader("Idempotency-Key") @Size(min = 16, max = 128) String idempotencyKey,
                                  @Valid @RequestBody ConcluirRequest request, Authentication authentication) {
        List<Map<String, Object>> lines = request.proposedWork().stream().map(line -> Map.<String, Object>of(
                "itemCatalogoId", line.catalogItemId().toString(),
                "descricaoCongelada", line.descriptionSnapshot(),
                "quantidade", line.quantity(),
                "valorUnitarioReferencia", line.referenceUnitAmount(),
                "moeda", line.currency())).toList();
        String role = authentication.getAuthorities().stream().findFirst()
                .map(authority -> authority.getAuthority().replaceFirst("^ROLE_", "")).orElse(null);
        var completion = service.concluirDiagnostico(osId, filialId, request.diagnosisId(), request.findings(),
                lines, idempotencyKey, new Ator(authentication.getName(), role));
        OrdemExecucao order = completion.order();
        DiagnosisView view = new DiagnosisView(request.diagnosisId(), osId, filialId, 1, "COMPLETED",
                order.laudo, order.diagnosticoFinalizadoEm);
        return ResponseEntity.status(completion.replayed() ? HttpStatus.OK : HttpStatus.CREATED).body(view);
    }
}
