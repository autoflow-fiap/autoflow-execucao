package com.autoflowexecucao.presentation.execucao;

import com.autoflowexecucao.application.service.ExecucaoService;
import com.autoflowexecucao.application.service.ExecucaoService.Ator;
import com.autoflowexecucao.application.service.ExecucaoService.ItemRequisitado;
import com.autoflowexecucao.application.service.ExecucaoService.ServicoAdicionalRequisitado;
import com.autoflowexecucao.domain.OrdemExecucao;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Operacoes de execucao por ordem de servico (id numerico do Atendimento). */
@RestController
@RequestMapping("/execucao/ordens-servico/{ordemServicoId}")
public class ExecucaoController {
    private final ExecucaoService execucao;

    public ExecucaoController(ExecucaoService execucao) {
        this.execucao = execucao;
    }

    public record LaudoRequest(@NotBlank String laudo) {
    }

    public record ItemRequest(@NotNull Long pecaInsumoId, @Min(1) int quantidade) {
    }

    public record ServicoAdicionalRequest(@NotNull Long servicoId, @Valid List<ItemRequest> itensNecessarios) {
    }

    public record ReparoAdicionalRequest(@NotEmpty @Valid List<ServicoAdicionalRequest> servicos) {
    }

    public record MecanicoRequest(@NotBlank String mecanicoId, String mecanicoEmail) {
    }

    private static Ator ator(Authentication authentication) {
        String papel = authentication.getAuthorities().stream().findFirst()
                .map(a -> a.getAuthority().replaceFirst("^ROLE_", "")).orElse(null);
        return new Ator(authentication.getName(), papel);
    }

    private static List<ItemRequisitado> itens(List<ItemRequest> itens) {
        return itens == null ? List.of()
                : itens.stream().map(i -> new ItemRequisitado(i.pecaInsumoId(), i.quantidade())).toList();
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('MECANICO','ATENDENTE','ADMIN')")
    public OrdemExecucao detalhar(@PathVariable Long ordemServicoId) {
        return execucao.buscar(ordemServicoId);
    }

    @PatchMapping("/diagnostico/laudo")
    @PreAuthorize("hasAnyRole('MECANICO','ADMIN')")
    public OrdemExecucao registrarLaudo(@PathVariable Long ordemServicoId, @Valid @RequestBody LaudoRequest request,
                                        Authentication authentication) {
        return execucao.registrarLaudo(ordemServicoId, request.laudo(), ator(authentication));
    }

    @PatchMapping("/servicos/{servicoId}/itens-necessarios")
    @PreAuthorize("hasAnyRole('MECANICO','ADMIN')")
    public OrdemExecucao definirItens(@PathVariable Long ordemServicoId, @PathVariable Long servicoId,
                                      @Valid @RequestBody List<ItemRequest> request, Authentication authentication) {
        return execucao.definirItensNecessarios(ordemServicoId, servicoId, itens(request), ator(authentication));
    }

    @PatchMapping("/diagnostico/finalizar")
    @PreAuthorize("hasAnyRole('MECANICO','ADMIN')")
    public OrdemExecucao finalizarDiagnostico(@PathVariable Long ordemServicoId, Authentication authentication) {
        return execucao.finalizarDiagnostico(ordemServicoId, ator(authentication));
    }

    @PatchMapping("/servicos/{servicoId}/iniciar")
    @PreAuthorize("hasAnyRole('MECANICO','ADMIN')")
    public OrdemExecucao iniciarServico(@PathVariable Long ordemServicoId, @PathVariable Long servicoId,
                                        Authentication authentication) {
        return execucao.iniciarServico(ordemServicoId, servicoId, ator(authentication));
    }

    @PatchMapping("/servicos/{servicoId}/finalizar")
    @PreAuthorize("hasAnyRole('MECANICO','ADMIN')")
    public OrdemExecucao finalizarServico(@PathVariable Long ordemServicoId, @PathVariable Long servicoId,
                                          Authentication authentication) {
        return execucao.finalizarServico(ordemServicoId, servicoId, ator(authentication));
    }

    @PostMapping("/reparos-adicionais")
    @PreAuthorize("hasAnyRole('MECANICO','ADMIN')")
    public ResponseEntity<OrdemExecucao> proporReparoAdicional(
            @PathVariable Long ordemServicoId, @Valid @RequestBody ReparoAdicionalRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String chave,
            Authentication authentication) {
        var servicos = request.servicos().stream()
                .map(s -> new ServicoAdicionalRequisitado(s.servicoId(), itens(s.itensNecessarios()))).toList();
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(execucao.proporReparoAdicional(ordemServicoId, servicos, chave, ator(authentication)));
    }

    @PatchMapping("/mecanico")
    @PreAuthorize("hasAnyRole('ATENDENTE','ADMIN')")
    public OrdemExecucao atribuirMecanico(@PathVariable Long ordemServicoId,
                                          @Valid @RequestBody MecanicoRequest request) {
        return execucao.atribuirMecanico(ordemServicoId, request.mecanicoId(), request.mecanicoEmail());
    }
}
