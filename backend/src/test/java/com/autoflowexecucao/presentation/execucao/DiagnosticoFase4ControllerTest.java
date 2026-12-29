package com.autoflowexecucao.presentation.execucao;

import com.autoflowexecucao.application.service.ExecucaoFase4Service;
import com.autoflowexecucao.application.service.ExecucaoService;
import com.autoflowexecucao.domain.OrdemExecucao;
import com.autoflowexecucao.presentation.ApiExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DiagnosticoFase4ControllerTest {
    private final ExecucaoFase4Service service = org.mockito.Mockito.mock(ExecucaoFase4Service.class);
    private MockMvc mvc;
    private UUID osId;
    private UUID branchId;
    private UUID diagnosisId;
    private String requestBody;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new DiagnosticoFase4Controller(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
        osId = UUID.randomUUID();
        branchId = UUID.randomUUID();
        diagnosisId = UUID.randomUUID();
        requestBody = """
                {
                  "diagnosisId": "%s",
                  "findings": "Ignition fault",
                  "proposedWork": [{
                    "catalogItemId": "%s",
                    "descriptionSnapshot": "Ignition repair",
                    "quantity": 1,
                    "referenceUnitAmount": "428.00",
                    "currency": "BRL"
                  }]
                }
                """.formatted(diagnosisId, UUID.randomUUID());
    }

    @Test
    void returnsCreatedForFirstCompletionAndMapsContractFields() throws Exception {
        OrdemExecucao order = completedOrder();
        when(service.concluirDiagnostico(eq(osId), eq(branchId), eq(diagnosisId), eq("Ignition fault"),
                anyList(), eq("f4-controller-idempotency-key-01"), any()))
                .thenReturn(new ExecucaoService.DiagnosisCompletion(order, false));

        mvc.perform(post("/api/v1/orders/{osId}/diagnosis/completions", osId)
                        .header("X-Branch-Id", branchId)
                        .header("Idempotency-Key", "f4-controller-idempotency-key-01")
                        .principal(new UsernamePasswordAuthenticationToken("mechanic-1", "",
                                List.of(new SimpleGrantedAuthority("ROLE_MECANICO"))))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.findings").value("Ignition fault"));

        verify(service).concluirDiagnostico(eq(osId), eq(branchId), eq(diagnosisId), eq("Ignition fault"),
                anyList(), eq("f4-controller-idempotency-key-01"), any());
    }

    @Test
    void returnsOkForIdempotentCompletionReplay() throws Exception {
        when(service.concluirDiagnostico(eq(osId), eq(branchId), eq(diagnosisId), eq("Ignition fault"),
                anyList(), eq("f4-controller-idempotency-key-02"), any()))
                .thenReturn(new ExecucaoService.DiagnosisCompletion(completedOrder(), true));

        mvc.perform(post("/api/v1/orders/{osId}/diagnosis/completions", osId)
                        .header("X-Branch-Id", branchId)
                        .header("Idempotency-Key", "f4-controller-idempotency-key-02")
                        .principal(new UsernamePasswordAuthenticationToken("mechanic-1", "",
                                List.of(new SimpleGrantedAuthority("ROLE_MECANICO"))))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diagnosisId").value(diagnosisId.toString()));
    }

    private static OrdemExecucao completedOrder() {
        OrdemExecucao order = new OrdemExecucao();
        order.laudo = "Ignition fault";
        order.diagnosticoFinalizadoEm = Instant.parse("2026-12-21T12:00:00Z");
        return order;
    }
}
