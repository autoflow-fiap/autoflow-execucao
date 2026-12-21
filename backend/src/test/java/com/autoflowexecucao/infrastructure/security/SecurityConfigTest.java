package com.autoflowexecucao.infrastructure.security;

import com.autoflowexecucao.application.service.ExecucaoService;
import com.autoflowexecucao.domain.OrdemExecucao;
import com.autoflowexecucao.presentation.execucao.ExecucaoController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ExecucaoController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class SecurityConfigTest {
    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ExecucaoService execucao;

    @MockitoBean
    private JwtService jwt;

    @BeforeEach
    void setUp() {
        when(execucao.buscar(1L)).thenReturn(new OrdemExecucao());
    }

    @Test
    void bloqueiaRequisicaoSemAutenticacao() throws Exception {
        mvc.perform(get("/execucao/ordens-servico/1"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(execucao);
    }

    @Test
    void permitePapeisAutorizadosNaConsulta() throws Exception {
        autenticarComo("ATENDENTE");

        mvc.perform(get("/execucao/ordens-servico/1")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().isOk());
    }

    @Test
    void negaOperacaoDoMecanicoAoAtendente() throws Exception {
        autenticarComo("ATENDENTE");

        mvc.perform(patch("/execucao/ordens-servico/1/diagnostico/finalizar")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void permiteOperacaoDoMecanicoAoAdministrador() throws Exception {
        autenticarComo("ADMIN");
        when(execucao.finalizarDiagnostico(any(Long.class), any())).thenReturn(new OrdemExecucao());

        mvc.perform(patch("/execucao/ordens-servico/1/diagnostico/finalizar")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().isOk());
    }

    private void autenticarComo(String role) {
        when(jwt.tokenValido("token")).thenReturn(true);
        when(jwt.subject("token")).thenReturn("usuario-1");
        when(jwt.role("token")).thenReturn(role);
    }
}
