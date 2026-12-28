package com.autoflowexecucao.presentation;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.infrastructure.persistence.ConflitoDeVersaoException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ApiExceptionHandlerTest {
    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void converteCadaTipoDeErroDaAplicacao() {
        assertErro(ApplicationException.badRequest("entrada"), HttpStatus.BAD_REQUEST, "entrada");
        assertErro(ApplicationException.notFound("ausente"), HttpStatus.NOT_FOUND, "ausente");
        assertErro(ApplicationException.conflict("conflito"), HttpStatus.CONFLICT, "conflito");
        assertErro(ApplicationException.forbidden("proibido"), HttpStatus.FORBIDDEN, "proibido");
    }

    @Test
    void traduzConflitoDeEscritaSemExporDetalhesInternos() {
        ResponseEntity<ProblemDetail> resposta = handler.concorrencia(
                new ConflitoDeVersaoException("versao interna"));

        assertEquals(HttpStatus.CONFLICT, resposta.getStatusCode());
        assertEquals("Conflito de escrita concorrente; tente novamente",
                resposta.getBody().getDetail());
    }

    @Test
    void agregaErrosDeValidacaoDosCampos() {
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
        BindingResult binding = mock(BindingResult.class);
        when(exception.getBindingResult()).thenReturn(binding);
        when(binding.getFieldErrors()).thenReturn(List.of(
                new FieldError("request", "nome", "nao deve estar em branco"),
                new FieldError("request", "quantidade", "deve ser maior que 0")));

        ResponseEntity<ProblemDetail> resposta = handler.validacao(exception);

        assertEquals(HttpStatus.BAD_REQUEST, resposta.getStatusCode());
        assertEquals("nome: nao deve estar em branco; quantidade: deve ser maior que 0",
                resposta.getBody().getDetail());
    }

    @Test
    void usaMensagemGenericaQuandoNaoHaErrosDeCampo() {
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
        BindingResult binding = mock(BindingResult.class);
        when(exception.getBindingResult()).thenReturn(binding);
        when(binding.getFieldErrors()).thenReturn(List.of());

        assertEquals("Requisicao invalida", handler.validacao(exception).getBody().getDetail());
    }

    private void assertErro(ApplicationException exception, HttpStatus status, String detalhe) {
        ResponseEntity<ProblemDetail> resposta = handler.aplicacao(exception);
        assertEquals(status, resposta.getStatusCode());
        assertEquals(detalhe, resposta.getBody().getDetail());
    }
}
