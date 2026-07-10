package com.certiflow.infrastructure.message.sqs;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageResponse;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@ApplicationScoped
public class SqsMessageReceiver {

    private static final Logger LOG = LoggerFactory.getLogger(SqsMessageReceiver.class);

    private final SqsClient sqsClient;
    private final ObjectMapper objectMapper;

    @Inject
    public SqsMessageReceiver(SqsClient sqsClient, ObjectMapper objectMapper) {
        this.sqsClient = sqsClient;
        this.objectMapper = objectMapper;
    }

    public List<Message> receiveMessages(String queueUrl) {
        return receiveMessages(queueUrl, 10, 20);
    }

    public List<Message> receiveMessages(String queueUrl, int maxMessages, int waitTimeSeconds) {
        ReceiveMessageRequest request = ReceiveMessageRequest.builder()
            .queueUrl(queueUrl)
            .maxNumberOfMessages(Math.min(maxMessages, 10))
            .waitTimeSeconds(Math.min(waitTimeSeconds, 20))
            .messageAttributeNames("All")
            .build();

        ReceiveMessageResponse response = sqsClient.receiveMessage(request);
        return response.messages() != null ? response.messages() : Collections.emptyList();
    }

    public void processMessages(String queueUrl, Consumer<Message> handler) {
        processMessages(queueUrl, handler, 10, 20);
    }

    public void processMessages(String queueUrl, Consumer<Message> handler, int maxMessages, int waitTimeSeconds) {
        List<Message> messages = receiveMessages(queueUrl, maxMessages, waitTimeSeconds);
        for (Message message : messages) {
            try {
                handler.accept(message);
                deleteMessage(queueUrl, message.receiptHandle());
            } catch (Exception e) {
                LOG.error("Error processing message {} from queue {}: {}",
                    message.messageId(), queueUrl, e.getMessage(), e);
            }
        }
    }

    public <T> void processMessages(String queueUrl, Class<T> payloadType, Consumer<T> handler) {
        List<Message> messages = receiveMessages(queueUrl);
        for (Message message : messages) {
            try {
                T payload = deserialize(message.body(), payloadType);
                handler.accept(payload);
                deleteMessage(queueUrl, message.receiptHandle());
            } catch (Exception e) {
                LOG.error("Error processing message {} from queue {}: {}",
                    message.messageId(), queueUrl, e.getMessage(), e);
            }
        }
    }

    public void deleteMessage(String queueUrl, String receiptHandle) {
        sqsClient.deleteMessage(DeleteMessageRequest.builder()
            .queueUrl(queueUrl)
            .receiptHandle(receiptHandle)
            .build());
    }

    public Map<String, String> getMessageAttributes(Message message) {
        if (message.messageAttributes() == null || message.messageAttributes().isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, String> result = new java.util.HashMap<>();
        for (Map.Entry<String, software.amazon.awssdk.services.sqs.model.MessageAttributeValue> entry : message.messageAttributes().entrySet()) {
            result.put(entry.getKey(), entry.getValue().stringValue());
        }
        return result;
    }

    private <T> T deserialize(String body, Class<T> clazz) {
        try {
            return objectMapper.readValue(body, clazz);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to deserialize SQS message", e);
        }
    }
}
