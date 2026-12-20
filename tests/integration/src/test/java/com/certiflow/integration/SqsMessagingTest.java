package com.certiflow.integration;

import java.util.Map;
import com.amazonaws.services.sqs.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class SqsMessagingTest extends BaseIntegrationTest {

    private String queueUrl;
    private String queueName;

    @BeforeEach
    void setUp() {
        queueName = "test-queue-" + UUID.randomUUID().toString().substring(0, 8);
        queueUrl = createQueue(queueName);
    }

    @Test
    void shouldSendMessageToQueue() {
        String messageBody = "{\"event\":\"supplier.created\",\"id\":\"123\"}";
        sendMessage(queueUrl, messageBody);

        ReceiveMessageResult result = sqsClient.receiveMessage(
            new ReceiveMessageRequest(queueUrl).withMaxNumberOfMessages(1).withWaitTimeSeconds(3));
        assertEquals(1, result.getMessages().size());
        assertEquals(messageBody, result.getMessages().get(0).getBody());
    }

    @Test
    void shouldReceiveMessageFromQueue() {
        sendMessage(queueUrl, "{\"action\":\"test\"}");

        String message = receiveMessage(queueUrl);
        assertEquals("{\"action\":\"test\"}", message);
    }

    @Test
    void shouldDeleteMessageAfterProcessing() {
        sendMessage(queueUrl, "{\"action\":\"delete-me\"}");

        ReceiveMessageResult result = sqsClient.receiveMessage(
            new ReceiveMessageRequest(queueUrl).withMaxNumberOfMessages(1).withWaitTimeSeconds(3));
        assertEquals(1, result.getMessages().size());

        String receiptHandle = result.getMessages().get(0).getReceiptHandle();
        sqsClient.deleteMessage(new DeleteMessageRequest(queueUrl, receiptHandle));

        ReceiveMessageResult afterDeletion = sqsClient.receiveMessage(
            new ReceiveMessageRequest(queueUrl).withMaxNumberOfMessages(1).withWaitTimeSeconds(3));
        assertTrue(afterDeletion.getMessages().isEmpty());
    }

    @Test
    void shouldSendMessageToDLQAfterMaxRetries() {
        String dlqName = queueName + "-dlq";
        String dlqUrl = createQueue(dlqName);

        String dlqArn = String.format("arn:aws:sqs:%s:%s:%s", REGION, ACCOUNT_ID, dlqName);
        String queueArn = String.format("arn:aws:sqs:%s:%s:%s", REGION, ACCOUNT_ID, queueName);

        sqsClient.setQueueAttributes(queueUrl, Map.of(
            "RedrivePolicy",
            "{\"deadLetterTargetArn\":\"" + dlqArn + "\",\"maxReceiveCount\":\"3\"}"
        ));

        sendMessage(queueUrl, "{\"event\":\"will-fail\"}");

        for (int i = 0; i < 3; i++) {
            ReceiveMessageResult result = sqsClient.receiveMessage(
                new ReceiveMessageRequest(queueUrl).withMaxNumberOfMessages(1).withVisibilityTimeout(0));
            if (!result.getMessages().isEmpty()) {
                sqsClient.changeMessageVisibility(queueUrl,
                    result.getMessages().get(0).getReceiptHandle(), 0);
            }
        }

        ReceiveMessageResult dlqResult = sqsClient.receiveMessage(
            new ReceiveMessageRequest(dlqUrl).withMaxNumberOfMessages(1).withWaitTimeSeconds(5));
        assertEquals(1, dlqResult.getMessages().size(), "Message should be in DLQ after max retries");
    }

    @Test
    void shouldUseLongPolling() {
        String longPollQueueName = queueName + "-longpoll";
        String longPollUrl = createQueue(longPollQueueName);

        long start = System.currentTimeMillis();
        ReceiveMessageResult result = sqsClient.receiveMessage(
            new ReceiveMessageRequest(longPollUrl)
                .withMaxNumberOfMessages(1)
                .withWaitTimeSeconds(3));
        long elapsed = System.currentTimeMillis() - start;

        assertTrue(elapsed >= 2000, "Long polling should wait at least 2s");
        assertTrue(result.getMessages().isEmpty());
    }

    @Test
    void shouldSendBatchMessages() {
        List<SendMessageBatchRequestEntry> entries = IntStream.range(0, 5)
            .mapToObj(i -> new SendMessageBatchRequestEntry()
                .withId("msg-" + i)
                .withMessageBody("{\"batch\":true,\"index\":" + i + "}"))
            .collect(Collectors.toList());

        SendMessageBatchResult batchResult = sqsClient.sendMessageBatch(queueUrl, entries);
        assertEquals(5, batchResult.getSuccessful().size());

        int receivedCount = 0;
        long deadline = System.currentTimeMillis() + 10000;
        while (receivedCount < 5 && System.currentTimeMillis() < deadline) {
            ReceiveMessageResult result = sqsClient.receiveMessage(
                new ReceiveMessageRequest(queueUrl).withMaxNumberOfMessages(10).withWaitTimeSeconds(3));
            receivedCount += result.getMessages().size();
            for (Message msg : result.getMessages()) {
                sqsClient.deleteMessage(queueUrl, msg.getReceiptHandle());
            }
        }
        assertEquals(5, receivedCount, "Should receive all 5 batch messages");
    }

    @Test
    void shouldGetQueueAttributes() {
        sendMessage(queueUrl, "{\"attr\":\"test\"}");
        sendMessage(queueUrl, "{\"attr\":\"test2\"}");

        GetQueueAttributesResult attrs = sqsClient.getQueueAttributes(
            new GetQueueAttributesRequest(queueUrl).withAttributeNames("ApproximateNumberOfMessages"));
        int approxCount = Integer.parseInt(attrs.getAttributes().get("ApproximateNumberOfMessages"));
        assertTrue(approxCount >= 2);
    }

    @Test
    void shouldHandleFifoQueue() {
        String fifoName = queueName + ".fifo";
        Map<String, String> attributes = new java.util.HashMap<>();
        attributes.put("FifoQueue", "true");
        attributes.put("ContentBasedDeduplication", "true");

        CreateQueueRequest createRequest = new CreateQueueRequest(fifoName)
            .withAttributes(attributes);
        String fifoUrl = sqsClient.createQueue(createRequest).getQueueUrl();

        String dedupId = UUID.randomUUID().toString();
        sendMessage(fifoUrl, "{\"fifo\":\"test\"}", "group-1", dedupId);
        sendMessage(fifoUrl, "{\"fifo\":\"test\"}", "group-1", dedupId);

        ReceiveMessageResult result = sqsClient.receiveMessage(
            new ReceiveMessageRequest(fifoUrl).withMaxNumberOfMessages(10).withWaitTimeSeconds(3));
        assertEquals(1, result.getMessages().size(), "FIFO should deduplicate identical messages");
    }

    @Test
    void shouldPurgeQueue() {
        sendMessage(queueUrl, "{\"purge\":\"true\"}");
        sendMessage(queueUrl, "{\"purge\":\"true\"}");

        sqsClient.purgeQueue(new PurgeQueueRequest(queueUrl));

        ReceiveMessageResult result = sqsClient.receiveMessage(
            new ReceiveMessageRequest(queueUrl).withMaxNumberOfMessages(10).withWaitTimeSeconds(3));
        assertTrue(result.getMessages().isEmpty(), "Queue should be empty after purge");
    }

    @Test
    void shouldReceiveMessagesInOrder() {
        String fifoName = queueName + "-order.fifo";
        Map<String, String> attrs = new java.util.HashMap<>();
        attrs.put("FifoQueue", "true");
        attrs.put("ContentBasedDeduplication", "true");
        String fifoUrl = sqsClient.createQueue(new CreateQueueRequest(fifoName).withAttributes(attrs)).getQueueUrl();

        for (int i = 0; i < 5; i++) {
            sendMessage(fifoUrl, "{\"seq\":" + i + "}", "order-group", UUID.randomUUID().toString());
        }

        for (int i = 0; i < 5; i++) {
            ReceiveMessageResult result = sqsClient.receiveMessage(
                new ReceiveMessageRequest(fifoUrl).withMaxNumberOfMessages(1).withWaitTimeSeconds(3));
            assertFalse(result.getMessages().isEmpty());
            String body = result.getMessages().get(0).getBody();
            assertTrue(body.contains("\"seq\":" + i), "Messages should be in order. Expected seq " + i + " but got " + body);
            sqsClient.deleteMessage(fifoUrl, result.getMessages().get(0).getReceiptHandle());
        }
    }
}
