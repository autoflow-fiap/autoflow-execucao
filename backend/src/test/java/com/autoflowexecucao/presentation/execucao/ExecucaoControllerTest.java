package com.autoflowexecucao.presentation.execucao;

import com.autoflowexecucao.application.service.ExecucaoService;
import com.autoflowexecucao.application.service.ExecucaoService.Ator;
import com.autoflowexecucao.application.service.ExecucaoService.ItemRequisitado;
import com.autoflowexecucao.application.service.ExecucaoService.ServicoAdicionalRequisitado;
import com.autoflowexecucao.domain.OrdemExecucao;
import com.autoflowexecucao.presentation.ApiExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ExecucaoControllerTest {
    private ExecucaoService execucao;
    private MockMvc mvc;
    private UsernamePasswordAuthenticationToken mecanico;

    @BeforeEach
    void setUp() {
        execucao = mock(ExecucaoService.class);
        mvc = MockMvcBuilders.standaloneSetup(new ExecucaoController(execucao))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
        mecanico = new UsernamePasswordAuthenticationToken(
                "mec-1", null, List.of(new SimpleGrantedAuthority("ROLE_MECANICO")));
    }

    @Test
    void detalhaOrdem() throws Exception {
        OrdemExecucao ordem = new OrdemExecucao();
        when(execucao.buscar(42L)).thenReturn(ordem);

        mvc.perform(get("/execucao/ordens-servico/42"))
                .andExpect(status().isOk());

        verify(execucao).buscar(42L);
    }

    @Test
    void registraLaudoComAtorDaAutenticacao() throws Exception {
        when(execucao.registrarLaudo(eq(42L), eq("Oleo vencido"), any())).thenReturn(new OrdemExecucao());

        mvc.perform(patch("/execucao/ordens-servico/42/diagnostico/laudo")
                        .principal(mecanico)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"laudo\":\"Oleo vencido\"}"))
                .andExpect(status().isOk());

        verify(execucao).registrarLaudo(42L, "Oleo vencido", new Ator("mec-1", "MECANICO"));
    }

    @Test
    void converteItensNecessariosParaServico() throws Exception {
        when(execucao.definirItensNecessarios(eq(42L), eq(7L), anyList(), any()))
                .thenReturn(new OrdemExecucao());
        ArgumentCaptor<List<ItemRequisitado>> itens = ArgumentCaptor.forClass(List.class);

        mvc.perform(patch("/execucao/ordens-servico/42/servicos/7/itens-necessarios")
                        .principal(mecanico)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [
                                  {"pecaInsumoId":3,"quantidade":2},
                                  {"pecaInsumoId":5,"quantidade":1}
                                ]
                                """))
                .andExpect(status().isOk());

        verify(execucao).definirItensNecessarios(eq(42L), eq(7L), itens.capture(),
                eq(new Ator("mec-1", "MECANICO")));
        assertEquals(List.of(new ItemRequisitado(3L, 2), new ItemRequisitado(5L, 1)), itens.getValue());
    }

    @Test
    void executaTransicoesDoDiagnosticoEServico() throws Exception {
        when(execucao.finalizarDiagnostico(anyLong(), any())).thenReturn(new OrdemExecucao());
        when(execucao.iniciarServico(anyLong(), anyLong(), any())).thenReturn(new OrdemExecucao());
        when(execucao.finalizarServico(anyLong(), anyLong(), any())).thenReturn(new OrdemExecucao());

        mvc.perform(patch("/execucao/ordens-servico/42/diagnostico/finalizar").principal(mecanico))
                .andExpect(status().isOk());
        mvc.perform(patch("/execucao/ordens-servico/42/servicos/7/iniciar").principal(mecanico))
                .andExpect(status().isOk());
        mvc.perform(patch("/execucao/ordens-servico/42/servicos/7/finalizar").principal(mecanico))
                .andExpect(status().isOk());

        Ator ator = new Ator("mec-1", "MECANICO");
        verify(execucao).finalizarDiagnostico(42L, ator);
        verify(execucao).iniciarServico(42L, 7L, ator);
        verify(execucao).finalizarServico(42L, 7L, ator);
    }

    @Test
    void propoeReparoAdicionalComChaveDeIdempotencia() throws Exception {
        when(execucao.proporReparoAdicional(anyLong(), anyList(), anyString(), any()))
                .thenReturn(new OrdemExecucao());
        ArgumentCaptor<List<ServicoAdicionalRequisitado>> servicos = ArgumentCaptor.forClass(List.class);

        mvc.perform(post("/execucao/ordens-servico/42/reparos-adicionais")
                        .principal(mecanico)
                        .header("Idempotency-Key", "reparo-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"servicos":[{
                                  "servicoId":9,
                                  "itensNecessarios":[{"pecaInsumoId":3,"quantidade":2}]
                                }]}
                                """))
                .andExpect(status().isAccepted());

        verify(execucao).proporReparoAdicional(eq(42L), servicos.capture(), eq("reparo-1"),
                eq(new Ator("mec-1", "MECANICO")));
        assertEquals(List.of(new ServicoAdicionalRequisitado(9L, List.of(new ItemRequisitado(3L, 2)))),
                servicos.getValue());
    }

    @Test
    void reparoAdicionalSemItensNormalizaListaParaVazia() throws Exception {
        when(execucao.proporReparoAdicional(anyLong(), anyList(), any(), any()))
                .thenReturn(new OrdemExecucao());
        ArgumentCaptor<List<ServicoAdicionalRequisitado>> servicos = ArgumentCaptor.forClass(List.class);

        mvc.perform(post("/execucao/ordens-servico/42/reparos-adicionais")
                        .principal(mecanico)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"servicos\":[{\"servicoId\":9}] }"))
                .andExpect(status().isAccepted());

        verify(execucao).proporReparoAdicional(eq(42L), servicos.capture(), any(),
                eq(new Ator("mec-1", "MECANICO")));
        assertEquals(List.of(new ServicoAdicionalRequisitado(9L, List.of())), servicos.getValue());
    }

    @Test
    void atribuiMecanico() throws Exception {
        when(execucao.atribuirMecanico(42L, "mec-2", "mec@teste.com")).thenReturn(new OrdemExecucao());

        mvc.perform(patch("/execucao/ordens-servico/42/mecanico")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mecanicoId\":\"mec-2\",\"mecanicoEmail\":\"mec@teste.com\"}"))
                .andExpect(status().isOk());

        verify(execucao).atribuirMecanico(42L, "mec-2", "mec@teste.com");
    }

    @Test
    void rejeitaRequisicoesInvalidasSemChamarServico() throws Exception {
        mvc.perform(patch("/execucao/ordens-servico/42/diagnostico/laudo")
                        .principal(mecanico)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"laudo\":\" \"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(patch("/execucao/ordens-servico/42/servicos/7/itens-necessarios")
                        .principal(mecanico)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"pecaInsumoId\":3,\"quantidade\":0}]"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/execucao/ordens-servico/42/reparos-adicionais")
                        .principal(mecanico)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"servicos\":[]}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(execucao);
    }
}
