package com.autoflowexecucao.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.BillingMode;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.GlobalSecondaryIndex;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.Projection;
import software.amazon.awssdk.services.dynamodb.model.ProjectionType;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;
import software.amazon.awssdk.services.dynamodb.model.ProvisionedThroughput;

/** Cria a tabela compatível com DynamoDB somente no profile local; nenhuma chamada AWS ocorre. */
@Component
@Profile("local")
public class DynamoLocalTableBootstrap implements ApplicationRunner {
    private final DynamoDbClient dynamo;
    private final String table;

    public DynamoLocalTableBootstrap(DynamoDbClient dynamo,
                                     @Value("${app.dynamodb.table}") String table) {
        this.dynamo = dynamo;
        this.table = table;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            dynamo.describeTable(request -> request.tableName(table));
            return;
        } catch (ResourceNotFoundException ignored) {
            // Primeiro boot do volume local.
        }
        dynamo.createTable(CreateTableRequest.builder().tableName(table)
                .attributeDefinitions(
                        AttributeDefinition.builder().attributeName("pk").attributeType(ScalarAttributeType.S).build(),
                        AttributeDefinition.builder().attributeName("sk").attributeType(ScalarAttributeType.S).build(),
                        AttributeDefinition.builder().attributeName("pendente").attributeType(ScalarAttributeType.S).build(),
                        AttributeDefinition.builder().attributeName("proximoEnvio").attributeType(ScalarAttributeType.S).build())
                .keySchema(KeySchemaElement.builder().attributeName("pk").keyType(KeyType.HASH).build(),
                        KeySchemaElement.builder().attributeName("sk").keyType(KeyType.RANGE).build())
                .globalSecondaryIndexes(GlobalSecondaryIndex.builder().indexName("pendentes-idx")
                        .keySchema(KeySchemaElement.builder().attributeName("pendente").keyType(KeyType.HASH).build(),
                                KeySchemaElement.builder().attributeName("proximoEnvio").keyType(KeyType.RANGE).build())
                        .projection(Projection.builder().projectionType(ProjectionType.ALL).build())
                        .provisionedThroughput(ProvisionedThroughput.builder().readCapacityUnits(1L)
                                .writeCapacityUnits(1L).build()).build())
                .billingMode(BillingMode.PROVISIONED)
                .provisionedThroughput(ProvisionedThroughput.builder().readCapacityUnits(5L)
                        .writeCapacityUnits(5L).build()).build());
        dynamo.waiter().waitUntilTableExists(request -> request.tableName(table));
    }
}
