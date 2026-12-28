package com.autoflowexecucao.presentation.catalogo;

import com.autoflowexecucao.application.service.CatalogoService;
import com.autoflowexecucao.application.service.CatalogoService.Pagina;
import com.autoflowexecucao.domain.PecaInsumo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/peca-insumo")
@PreAuthorize("hasAnyRole('ATENDENTE','ADMIN')")
public class PecaInsumoController {
    private final CatalogoService catalogo;

    public PecaInsumoController(CatalogoService catalogo) {
        this.catalogo = catalogo;
    }

    public record PecaInsumoRequest(@NotBlank String nome, @NotNull @DecimalMin("0.0") BigDecimal valor,
                                    @Min(0) int quantidade, @NotNull PecaInsumo.Tipo tipo) {
    }

    public record PecaInsumoAtualizacaoRequest(String nome, @DecimalMin("0.0") BigDecimal valor,
                                               @Min(0) Integer quantidade, PecaInsumo.Tipo tipo) {
    }

    public record AjusteEstoqueRequest(int delta, @NotBlank String motivo) {
    }

    @PostMapping
    public ResponseEntity<PecaInsumo> criar(@Valid @RequestBody PecaInsumoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                catalogo.criarPeca(request.nome(), request.valor(), request.quantidade(), request.tipo()));
    }

    @GetMapping("/{id}")
    public PecaInsumo buscar(@PathVariable Long id) {
        return catalogo.buscarPeca(id);
    }

    @GetMapping
    public Pagina<PecaInsumo> listar(@RequestParam(required = false) String nome,
                                     @RequestParam(required = false) PecaInsumo.Tipo tipo,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "10") int size) {
        return catalogo.listarPecas(nome, tipo, page, size);
    }

    @PatchMapping("/{id}/atualizacao")
    public PecaInsumo atualizar(@PathVariable Long id, @Valid @RequestBody PecaInsumoAtualizacaoRequest request) {
        return catalogo.atualizarPeca(id, request.nome(), request.valor(), request.quantidade(), request.tipo());
    }

    @PostMapping("/{id}/ajustes-estoque")
    public PecaInsumo ajustarEstoque(@PathVariable Long id, @Valid @RequestBody AjusteEstoqueRequest request) {
        return catalogo.ajustarEstoque(id, request.delta(), request.motivo());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        catalogo.removerPeca(id);
        return ResponseEntity.noContent().build();
    }
}
