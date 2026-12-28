package com.autoflowexecucao.infrastructure.persistence;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Delete;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Tabela unica do Execution: pk/sk, atributos json e versao, e GSI esparso {@code pendentes-idx}
 * (pendente/proximoEnvio) usado pela outbox.
 */
@Repository
public class DynamoDocumentoStore implements DocumentoStore {
    static final String GSI_PENDENTES = "pendentes-idx";

    private final DynamoDbClient dynamo;
    private final String tabela;

    public DynamoDocumentoStore(DynamoDbClient dynamo, @Value("${app.dynamodb.table}") String tabela) {
        this.dynamo = dynamo;
        this.tabela = tabela;
    }

    @Override
    public Optional<Documento> buscar(String pk, String sk) {
        var item = dynamo.getItem(GetItemRequest.builder().tableName(tabela).consistentRead(true)
                .key(Map.of("pk", s(pk), "sk", s(sk))).build()).item();
        return item == null || item.isEmpty() ? Optional.empty() : Optional.of(paraDocumento(item));
    }

    @Override
    public List<Documento> listar(String pk) {
        List<Documento> resultado = new ArrayList<>();
        Map<String, AttributeValue> inicio = null;
        do {
            var resposta = dynamo.query(QueryRequest.builder().tableName(tabela).consistentRead(true)
                    .keyConditionExpression("pk = :pk").expressionAttributeValues(Map.of(":pk", s(pk)))
                    .exclusiveStartKey(inicio).build());
            resposta.items().forEach(item -> resultado.add(paraDocumento(item)));
            inicio = resposta.hasLastEvaluatedKey() ? resposta.lastEvaluatedKey() : null;
        } while (inicio != null);
        return resultado;
    }

    @Override
    public List<Documento> pendentes(String ate, int limite) {
        var resposta = dynamo.query(QueryRequest.builder().tableName(tabela).indexName(GSI_PENDENTES)
                .keyConditionExpression("pendente = :p AND proximoEnvio <= :ate")
                .expressionAttributeValues(Map.of(":p", s("1"), ":ate", s(ate))).limit(limite).build());
        return resposta.items().stream().map(DynamoDocumentoStore::paraDocumento).toList();
    }

    @Override
    public void gravar(List<Operacao> operacoes) {
        if (operacoes.isEmpty()) return;
        List<TransactWriteItem> itens = new ArrayList<>();
        for (Operacao op : operacoes) {
            Map<String, AttributeValue> chave = Map.of("pk", s(op.pk()), "sk", s(op.sk()));
            switch (op.tipo()) {
                case CRIAR -> itens.add(TransactWriteItem.builder().put(Put.builder().tableName(tabela)
                        .item(item(op, 1)).conditionExpression("attribute_not_exists(pk)").build()).build());
                case SUBSTITUIR -> itens.add(TransactWriteItem.builder().put(Put.builder().tableName(tabela)
                        .item(item(op, op.versaoEsperada() + 1)).conditionExpression("versao = :v")
                        .expressionAttributeValues(Map.of(":v", n(op.versaoEsperada()))).build()).build());
                case REMOVER -> itens.add(TransactWriteItem.builder().delete(Delete.builder().tableName(tabela)
                        .key(chave).conditionExpression("versao = :v")
                        .expressionAttributeValues(Map.of(":v", n(op.versaoEsperada()))).build()).build());
            }
        }
        try {
            dynamo.transactWriteItems(TransactWriteItemsRequest.builder().transactItems(itens).build());
        } catch (TransactionCanceledException exception) {
            throw new ConflitoDeVersaoException("Conflito de escrita concorrente", exception);
        }
    }

    @Override
    public long proximoId(String contador) {
        var atributos = dynamo.updateItem(UpdateItemRequest.builder().tableName(tabela)
                .key(Map.of("pk", s("CONTADOR"), "sk", s(contador)))
                .updateExpression("ADD valor :um").expressionAttributeValues(Map.of(":um", n(1)))
                .returnValues(ReturnValue.UPDATED_NEW).build()).attributes();
        return Long.parseLong(atributos.get("valor").n());
    }

    private static Map<String, AttributeValue> item(Operacao op, long versao) {
        var item = new java.util.HashMap<String, AttributeValue>();
        item.put("pk", s(op.pk()));
        item.put("sk", s(op.sk()));
        item.put("json", s(op.json()));
        item.put("versao", n(versao));
        if (op.proximoEnvio() != null) {
            item.put("pendente", s("1"));
            item.put("proximoEnvio", s(op.proximoEnvio()));
        }
        return item;
    }

    private static Documento paraDocumento(Map<String, AttributeValue> item) {
        AttributeValue envio = item.get("proximoEnvio");
        return new Documento(item.get("pk").s(), item.get("sk").s(), item.get("json").s(),
                Long.parseLong(item.get("versao").n()), envio == null ? null : envio.s());
    }

    private static AttributeValue s(String valor) {
        return AttributeValue.builder().s(valor).build();
    }

    private static AttributeValue n(long valor) {
        return AttributeValue.builder().n(Long.toString(valor)).build();
    }
}
