package com.autoflowexecucao.application.service;

import com.autoflowexecucao.application.exception.ApplicationException;
import com.autoflowexecucao.domain.OrdemExecucao;
import com.autoflowexecucao.infrastructure.persistence.DocumentoJson;
import com.autoflowexecucao.infrastructure.persistence.DocumentoStore;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Valida a identidade pública da OS e coordena a conclusão do diagnóstico. */
@Service
public class ConclusaoDiagnosticoService {
    private final DocumentoStore store;
    private final DocumentoJson json;
    private final ExecucaoService execucao;

    public ConclusaoDiagnosticoService(DocumentoStore store, DocumentoJson json, ExecucaoService execucao) {
        this.store = store;
        this.json = json;
        this.execucao = execucao;
    }

    public ExecucaoService.DiagnosisCompletion concluirDiagnostico(UUID osId, UUID filialId, UUID diagnosisId,
                                                                   String findings,
                                                                   List<Map<String, Object>> proposedWork,
                                                                   String idempotencyKey, ExecucaoService.Ator ator) {
        var document = store.buscar(ExecucaoComandoService.PK_INTEGRATION_ORDER, osId.toString())
                .orElseThrow(() -> ApplicationException.notFound("Identidade F4 da OS não encontrada"));
        JsonNode identity;
        try {
            identity = json.mapper().readTree(document.json());
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Identidade F4 local inválida", exception);
        }
        if (!filialId.toString().equals(identity.path("filialId").asText())) {
            throw ApplicationException.conflict("X-Branch-Id não corresponde à filial persistida da OS");
        }
        if (!diagnosisId.toString().equals(identity.path("diagnosticoId").asText())) {
            throw ApplicationException.conflict("diagnosisId não corresponde à identidade persistida da OS");
        }
        if (idempotencyKey == null || idempotencyKey.length() < 16 || idempotencyKey.length() > 128) {
            throw ApplicationException.badRequest("Idempotency-Key deve conter entre 16 e 128 caracteres");
        }
        String requestHash = fingerprint(osId, filialId, diagnosisId, findings, proposedWork);
        return execucao.concluirDiagnostico(identity.path("localOsId").asLong(), osId, filialId,
                diagnosisId, findings, proposedWork, identity.path("causaId").asText(),
                idempotencyKey, requestHash, ator);
    }

    private String fingerprint(UUID osId, UUID filialId, UUID diagnosisId, String findings,
                               List<Map<String, Object>> proposedWork) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("osId", osId.toString());
        request.put("filialId", filialId.toString());
        request.put("diagnosisId", diagnosisId.toString());
        request.put("findings", findings);
        request.put("proposedWork", proposedWork.stream().map(java.util.TreeMap::new).toList());
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(json.escrever(request).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 indisponível", exception);
        }
    }
}
