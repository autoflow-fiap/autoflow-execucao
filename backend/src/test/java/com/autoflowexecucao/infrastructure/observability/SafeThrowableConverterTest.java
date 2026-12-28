package com.autoflowexecucao.infrastructure.observability;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SafeThrowableConverterTest {
    private final SafeThrowableConverter converter = new SafeThrowableConverter();

    @Test
    void retornaNuloQuandoNaoExisteExcecao() {
        ILoggingEvent event = mock(ILoggingEvent.class);

        assertNull(converter.convert(event));
    }

    @Test
    void retornaSomenteONomeDaClasseDaExcecao() {
        ILoggingEvent event = mock(ILoggingEvent.class);
        IThrowableProxy proxy = mock(IThrowableProxy.class);
        when(event.getThrowableProxy()).thenReturn(proxy);
        when(proxy.getClassName()).thenReturn("java.lang.IllegalStateException");

        assertEquals("java.lang.IllegalStateException", converter.convert(event));
    }
}
