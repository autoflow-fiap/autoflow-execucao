package com.autoflowexecucao.infrastructure.persistence;

public class ConflitoDeVersaoException extends RuntimeException {
    public ConflitoDeVersaoException(String message, Throwable cause) {
        super(message, cause);
    }

    public ConflitoDeVersaoException(String message) {
        super(message);
    }
}
