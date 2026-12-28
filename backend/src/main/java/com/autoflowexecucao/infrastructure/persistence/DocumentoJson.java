package com.autoflowexecucao.infrastructure.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

/** Serializacao dos documentos armazenados. */
@Component
public class DocumentoJson {
    private final ObjectMapper mapper;

    public DocumentoJson(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public <T> T ler(DocumentoStore.Documento documento, Class<T> tipo) {
        try {
            return mapper.readValue(documento.json(), tipo);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Documento corrompido: " + documento.pk() + "/" + documento.sk(),
                    exception);
        }
    }

    public String escrever(Object valor) {
        try {
            return mapper.writeValueAsString(valor);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Falha ao serializar documento", exception);
        }
    }

    public ObjectMapper mapper() {
        return mapper;
    }
}
