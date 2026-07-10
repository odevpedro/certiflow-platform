package com.certiflow.infrastructure.message.sqs;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.MessageAttributeValue;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageResponse;

import java.util.HashMap;
import java.util.Map;

@ApplicationScoped
public class SqsMessageSender {

    private static final Logger LOG = LoggerFactory.getLogger(SqsMessageSender.class);

    private final SqsClient sqsClient;
    private final ObjectMapper objectMapper;

    @Inject
    public SqsMessageSender(SqsClient sqsClient, ObjectMapper objectMapper) {
        this.sqsClient = sqsClient;
        this.objectMapper = objectMapper;
    }

    public String sendMessage(String queueUrl, Object payload) {
        return sendMessage(queueUrl, payload, Map.of());
    }

    public String sendMessage(String queueUrl, Object payload, Map<String, String> attributes) {
        try {
            String messageBody;
            if (payload instanceof String s) {
                messageBody = s;
            } else {
                messageBody = objectMapper.writeValueAsString(payload);
            }

            SendMessageRequest.Builder builder = SendMessageRequest.builder()
                .queueUrl(queueUrl)
                .messageBody(messageBody);

            if (attributes != null && !attributes.isEmpty()) {
                Map<String, MessageAttributeValue> messageAttributes = new HashMap<>();
                for (Map.Entry<String, String> entry : attributes.entrySet()) {
                    messageAttributes.put(entry.getKey(),
                        MessageAttributeValue.builder()
                            .stringValue(entry.getValue())
                            .dataType("String")
                            .build());
                }
                builder.messageAttributes(messageAttributes);
            }

            SendMessageResponse response = sqsClient.sendMessage(builder.build());
            LOG.debug("Message sent to SQS queue {} with messageId {}", queueUrl, response.messageId());
            return response.messageId();
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize message payload", e);
        }
    }

    public String sendMessageWithDeduplication(String queueUrl, Object payload, String deduplicationId,
                                                String groupId, Map<String, String> attributes) {
        try {
            String messageBody;
            if (payload instanceof String s) {
                messageBody = s;
            } else {
                messageBody = objectMapper.writeValueAsString(payload);
            }

            SendMessageRequest.Builder builder = SendMessageRequest.builder()
                .queueUrl(queueUrl)
                .messageBody(messageBody)
                .messageDeduplicationId(deduplicationId)
                .messageGroupId(groupId);

            if (attributes != null && !attributes.isEmpty()) {
                Map<String, MessageAttributeValue> messageAttributes = new HashMap<>();
                for (Map.Entry<String, String> entry : attributes.entrySet()) {
                    messageAttributes.put(entry.getKey(),
                        MessageAttributeValue.builder()
                            .stringValue(entry.getValue())
                            .dataType("String")
                            .build());
                }
                builder.messageAttributes(messageAttributes);
            }

            SendMessageResponse response = sqsClient.sendMessage(builder.build());
            LOG.debug("Message sent to FIFO queue {} with messageId {}", queueUrl, response.messageId());
            return response.messageId();
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize message payload", e);
        }
    }
}
