package com.certiflow.integration;

import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.services.dynamodbv2.AmazonDynamoDB;
import com.amazonaws.services.dynamodbv2.AmazonDynamoDBClientBuilder;
import com.amazonaws.services.dynamodbv2.model.*;
import com.amazonaws.services.eventbridge.AmazonEventBridge;
import com.amazonaws.services.eventbridge.AmazonEventBridgeClientBuilder;
import com.amazonaws.services.lambda.AWSLambda;
import com.amazonaws.services.lambda.AWSLambdaClientBuilder;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;
import com.amazonaws.services.sqs.AmazonSQS;
import com.amazonaws.services.sqs.AmazonSQSClientBuilder;
import com.amazonaws.services.sqs.model.ReceiveMessageRequest;
import com.amazonaws.services.sqs.model.SendMessageRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.testcontainers.containers.localstack.LocalStackContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.*;
import java.util.concurrent.TimeUnit;


@Testcontainers
public abstract class BaseIntegrationTest {

    protected static final DockerImageName LOCALSTACK_IMAGE = DockerImageName.parse("localstack/localstack:3.0");
    protected static final String REGION = "us-east-1";
    protected static final String ACCOUNT_ID = "000000000000";
    protected static final String NAMESPACE = "certiflow-test";

    @Container
    protected static LocalStackContainer localstack = new LocalStackContainer(LOCALSTACK_IMAGE)
        .withEnv("AWS_DEFAULT_REGION", REGION)
        .withEnv("AWS_ACCESS_KEY_ID", "test")
        .withEnv("AWS_SECRET_ACCESS_KEY", "test")
        .withEnv("SKIP_SIGNATURE_VALIDATION", "1");

    protected static AmazonS3 s3Client;
    protected static AmazonDynamoDB dynamoClient;
    protected static AmazonSQS sqsClient;
    protected static AmazonEventBridge eventBridgeClient;
    protected static AWSLambda lambdaClient;
    protected static ObjectMapper objectMapper;

    protected static String mainTableName = NAMESPACE + "-main";
    protected static String documentBucketName = NAMESPACE + "-documents";
    protected static String eventBusName = NAMESPACE + "-events";

    @BeforeAll
    static void setUpInfrastructure() {
        objectMapper = new ObjectMapper();

        s3Client = AmazonS3ClientBuilder.standard()
            .withEndpointConfiguration(getEndpointConfiguration())
            .withCredentials(getCredentials())
            .withPathStyleAccessEnabled(true)
            .build();

        dynamoClient = AmazonDynamoDBClientBuilder.standard()
            .withEndpointConfiguration(getEndpointConfiguration())
            .withCredentials(getCredentials())
            .build();

        sqsClient = AmazonSQSClientBuilder.standard()
            .withEndpointConfiguration(getEndpointConfiguration())
            .withCredentials(getCredentials())
            .build();

        eventBridgeClient = AmazonEventBridgeClientBuilder.standard()
            .withEndpointConfiguration(getEndpointConfiguration())
            .withCredentials(getCredentials())
            .build();

        lambdaClient = AWSLambdaClientBuilder.standard()
            .withEndpointConfiguration(getEndpointConfiguration())
            .withCredentials(getCredentials())
            .build();

        createBucket(documentBucketName);
        createMainTable();
        createEventBus(eventBusName);
    }

    protected static AwsClientBuilder.EndpointConfiguration getEndpointConfiguration() {
        return new AwsClientBuilder.EndpointConfiguration(
            localstack.getEndpoint().toString(), REGION);
    }

    protected static AWSStaticCredentialsProvider getCredentials() {
        return new AWSStaticCredentialsProvider(new BasicAWSCredentials("test", "test"));
    }

    protected static void createBucket(String bucketName) {
        if (!s3Client.doesBucketExistV2(bucketName)) {
            s3Client.createBucket(bucketName);
        }
    }

    protected static void createTable(String tableName, List<AttributeDefinition> attributeDefinitions,
                                       List<KeySchemaElement> keySchema, List<GlobalSecondaryIndex> gsiList,
                                       BillingMode billingMode) {
        try {
            dynamoClient.describeTable(tableName);
        } catch (ResourceNotFoundException e) {
            CreateTableRequest request = new CreateTableRequest()
                .withTableName(tableName)
                .withAttributeDefinitions(attributeDefinitions)
                .withKeySchema(keySchema)
                .withGlobalSecondaryIndexes(gsiList)
                .withBillingMode(billingMode)
                .withTags(new Tag().withKey("Environment").withValue("test"));
            dynamoClient.createTable(request);
            waitForTableActive(tableName);
        }
    }

    protected static void createMainTable() {
        List<AttributeDefinition> attrs = Arrays.asList(
            new AttributeDefinition("PK", ScalarAttributeType.S),
            new AttributeDefinition("SK", ScalarAttributeType.S),
            new AttributeDefinition("GSI1PK", ScalarAttributeType.S),
            new AttributeDefinition("GSI1SK", ScalarAttributeType.S),
            new AttributeDefinition("GSI2PK", ScalarAttributeType.S),
            new AttributeDefinition("GSI2SK", ScalarAttributeType.S)
        );

        List<KeySchemaElement> keySchema = List.of(
            new KeySchemaElement("PK", KeyType.HASH),
            new KeySchemaElement("SK", KeyType.RANGE)
        );

        List<GlobalSecondaryIndex> gsiList = Arrays.asList(
            new GlobalSecondaryIndex()
                .withIndexName("GSI1")
                .withKeySchema(
                    new KeySchemaElement("GSI1PK", KeyType.HASH),
                    new KeySchemaElement("GSI1SK", KeyType.RANGE))
                .withProjection(new Projection().withProjectionType(ProjectionType.ALL)),
            new GlobalSecondaryIndex()
                .withIndexName("GSI2")
                .withKeySchema(
                    new KeySchemaElement("GSI2PK", KeyType.HASH),
                    new KeySchemaElement("GSI2SK", KeyType.RANGE))
                .withProjection(new Projection().withProjectionType(ProjectionType.ALL))
        );

        createTable(mainTableName, attrs, keySchema, gsiList, BillingMode.PAY_PER_REQUEST);
    }

    protected static void waitForTableActive(String tableName) {
        long deadline = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(30);
        while (System.currentTimeMillis() < deadline) {
            try {
                TableDescription desc = dynamoClient.describeTable(tableName).getTable();
                if ("ACTIVE".equals(desc.getTableStatus())) {
                    return;
                }
            } catch (ResourceNotFoundException e) {
            }
            sleep(500);
        }
        throw new RuntimeException("Table " + tableName + " did not become active within 30s");
    }

    // Queue URLs advertised by LocalStack use the container's internal port.
    protected static String mappedQueueUrl(String queueUrl) {
        String path = java.net.URI.create(queueUrl).getRawPath();
        return localstack.getEndpoint().resolve(path).toString();
    }

    protected static String createQueue(String queueName) {
        String url = mappedQueueUrl(sqsClient.createQueue(queueName).getQueueUrl());
        return url;
    }

    protected static void createEventBus(String busName) {
        eventBridgeClient.createEventBus(new com.amazonaws.services.eventbridge.model.CreateEventBusRequest()
            .withName(busName));
    }

    protected static void putEvent(String busName, String source, String detailType, String detail) {
        eventBridgeClient.putEvents(new com.amazonaws.services.eventbridge.model.PutEventsRequest()
            .withEntries(new com.amazonaws.services.eventbridge.model.PutEventsRequestEntry()
                .withEventBusName(busName)
                .withSource(source)
                .withDetailType(detailType)
                .withDetail(detail)));
    }

    protected static void sendMessage(String queueUrl, String body) {
        sqsClient.sendMessage(new SendMessageRequest(queueUrl, body));
    }

    protected static void sendMessage(String queueUrl, String body, String groupId, String dedupId) {
        sqsClient.sendMessage(new SendMessageRequest(queueUrl, body)
            .withMessageGroupId(groupId)
            .withMessageDeduplicationId(dedupId));
    }

    protected static void exhaustReceives(String queueUrl, int maxReceives) {
        // Release each unsuccessful delivery. The next poll triggers redrive.
        for (int attempt = 0; attempt < maxReceives; attempt++) {
            var batch = sqsClient.receiveMessage(new ReceiveMessageRequest(queueUrl)
                .withMaxNumberOfMessages(10).withWaitTimeSeconds(2));
            org.junit.jupiter.api.Assertions.assertFalse(batch.getMessages().isEmpty());
            for (var message : batch.getMessages()) {
                sqsClient.changeMessageVisibility(queueUrl, message.getReceiptHandle(), 0);
            }
        }
        var remaining = sqsClient.receiveMessage(new ReceiveMessageRequest(queueUrl)
            .withMaxNumberOfMessages(10).withWaitTimeSeconds(1));
        org.junit.jupiter.api.Assertions.assertTrue(remaining.getMessages().isEmpty());
    }

    protected static String receiveMessage(String queueUrl) {
        var result = sqsClient.receiveMessage(new ReceiveMessageRequest(queueUrl)
            .withMaxNumberOfMessages(1)
            .withWaitTimeSeconds(5));
        if (result.getMessages().isEmpty()) {
            return null;
        }
        return result.getMessages().get(0).getBody();
    }

    protected static void purgeQueue(String queueUrl) {
        sqsClient.purgeQueue(new com.amazonaws.services.sqs.model.PurgeQueueRequest(queueUrl));
    }

    protected static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    protected static String createQueueAndSubscribeToEventBus(String queueName, String busName,
                                                               String source, String detailType) {
        String queueUrl = createQueue(queueName);
        String queueArn = String.format("arn:aws:sqs:%s:%s:%s", REGION, ACCOUNT_ID, queueName);

        createQueue(queueName + "-dlq");
        sqsClient.setQueueAttributes(queueUrl, Map.of(
            "VisibilityTimeout", "30",
            "RedrivePolicy", "{\"deadLetterTargetArn\":\"" + queueArn + "-dlq\",\"maxReceiveCount\":\"3\"}"
        ));

        String ruleName = queueName + "-rule";
        eventBridgeClient.putRule(new com.amazonaws.services.eventbridge.model.PutRuleRequest()
            .withName(ruleName)
            .withEventBusName(busName)
            .withEventPattern("{\"source\":[\"" + source + "\"],\"detail-type\":[\"" + detailType + "\"]}")
            .withState("ENABLED"));

        eventBridgeClient.putTargets(new com.amazonaws.services.eventbridge.model.PutTargetsRequest()
            .withRule(ruleName)
            .withEventBusName(busName)
            .withTargets(new com.amazonaws.services.eventbridge.model.Target()
                .withId(queueName + "-target")
                .withArn(queueArn)));

        return queueUrl;
    }

    protected static void updateItem(String table, Map<String, AttributeValue> key,
                                     Map<String, String> names, Map<String, AttributeValue> values,
                                     String expression) {
        dynamoClient.updateItem(new UpdateItemRequest()
            .withTableName(table)
            .withKey(key)
            .withExpressionAttributeNames(names)
            .withExpressionAttributeValues(values)
            .withUpdateExpression(expression));
    }

    protected static String putItem(Map<String, AttributeValue> item) {
        dynamoClient.putItem(mainTableName, item);
        return item.get("PK").getS();
    }

    protected static Map<String, AttributeValue> getItem(String pk, String sk) {
        return dynamoClient.getItem(mainTableName,
            Map.of("PK", new AttributeValue(pk), "SK", new AttributeValue(sk))).getItem();
    }

    protected static Map<String, AttributeValue> createTenantItem(String tenantId, String name) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("PK", new AttributeValue("TENANT#" + tenantId));
        item.put("SK", new AttributeValue("PROFILE#" + tenantId));
        item.put("GSI1PK", new AttributeValue("TENANT"));
        item.put("GSI1SK", new AttributeValue("TENANT#" + tenantId));
        item.put("entityType", new AttributeValue("TENANT"));
        item.put("tenantId", new AttributeValue(tenantId));
        item.put("name", new AttributeValue(name));
        item.put("createdAt", new AttributeValue(new java.util.Date().toString()));
        item.put("status", new AttributeValue("ACTIVE"));
        return item;
    }

    protected static Map<String, AttributeValue> createUserItem(String tenantId, String userId, String email, String role) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("PK", new AttributeValue("TENANT#" + tenantId));
        item.put("SK", new AttributeValue("USER#" + userId));
        item.put("GSI1PK", new AttributeValue("USER#" + email));
        item.put("GSI1SK", new AttributeValue("USER#" + userId));
        item.put("entityType", new AttributeValue("USER"));
        item.put("tenantId", new AttributeValue(tenantId));
        item.put("userId", new AttributeValue(userId));
        item.put("email", new AttributeValue(email));
        item.put("role", new AttributeValue(role));
        item.put("status", new AttributeValue("ACTIVE"));
        return item;
    }

    protected static Map<String, AttributeValue> createSupplierItem(String tenantId, String supplierId, String name) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("PK", new AttributeValue("TENANT#" + tenantId));
        item.put("SK", new AttributeValue("SUPPLIER#" + supplierId));
        item.put("GSI1PK", new AttributeValue("SUPPLIER"));
        item.put("GSI1SK", new AttributeValue("SUPPLIER#" + supplierId));
        item.put("entityType", new AttributeValue("SUPPLIER"));
        item.put("tenantId", new AttributeValue(tenantId));
        item.put("supplierId", new AttributeValue(supplierId));
        item.put("name", new AttributeValue(name));
        item.put("status", new AttributeValue("INVITED"));
        item.put("complianceStatus", new AttributeValue("NOT_EVALUATED"));
        return item;
    }
}
