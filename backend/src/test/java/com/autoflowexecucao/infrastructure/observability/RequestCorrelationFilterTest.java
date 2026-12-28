package com.autoflowexecucao.infrastructure.observability;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.io.IOException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RequestCorrelationFilterTest {
    @AfterEach
    void limparMdc() {
        MDC.clear();
    }

    @Test
    void preservaRequestIdValidoNoCabecalhoEMdcDuranteRequisicao() throws Exception {
        RequestCorrelationFilter filtro = new RequestCorrelationFilter(false);
        HttpServletRequest request = request("/execucao/ordens-servico/1", "GET");
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(request.getHeader(RequestCorrelationFilter.HEADER_NAME)).thenReturn("req_123.abc-1");
        doAnswer(invocation -> {
            assertEquals("req_123.abc-1", MDC.get(RequestCorrelationFilter.MDC_KEY));
            return null;
        }).when(chain).doFilter(request, response);

        filtro.doFilterInternal(request, response, chain);

        verify(response).setHeader(RequestCorrelationFilter.HEADER_NAME, "req_123.abc-1");
        assertNull(MDC.get(RequestCorrelationFilter.MDC_KEY));
    }

    @Test
    void geraRequestIdQuandoCabecalhoAusenteOuInseguro() {
        String ausente = RequestCorrelationFilter.validatedRequestId(null);
        String inseguro = RequestCorrelationFilter.validatedRequestId("id com espacos");
        String longo = RequestCorrelationFilter.validatedRequestId("a".repeat(129));

        assertDoesNotThrow(() -> UUID.fromString(ausente));
        assertDoesNotThrow(() -> UUID.fromString(inseguro));
        assertDoesNotThrow(() -> UUID.fromString(longo));
    }

    @Test
    void removeMdcMesmoQuandoProximaEtapaFalha() throws Exception {
        RequestCorrelationFilter filtro = new RequestCorrelationFilter(true);
        HttpServletRequest request = request("/clientes/me", "GET");
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        doThrow(new ServletException("falha")).when(chain).doFilter(request, response);

        assertThrows(ServletException.class, () -> filtro.doFilterInternal(request, response, chain));
        assertNull(MDC.get(RequestCorrelationFilter.MDC_KEY));
    }

    @Test
    void processaHealthProbeSemAlterarFluxo() throws Exception {
        RequestCorrelationFilter filtro = new RequestCorrelationFilter(false);
        HttpServletRequest request = request("/actuator/health/liveness", "GET");
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        filtro.doFilterInternal(request, response, chain);

        verify(chain).doFilter(request, response);
    }

    private static HttpServletRequest request(String uri, String method) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn(uri);
        when(request.getMethod()).thenReturn(method);
        return request;
    }
}
