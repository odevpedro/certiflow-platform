package com.certiflow.integration;

import com.amazonaws.services.sqs.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DlqAndRetryTest extends BaseIntegrationTest {

    private String sourceQueueUrl;
    private String dlqUrl;
    private String sourceQueueName;
    private String dlqName;

    @BeforeEach
    void setUp() {
        sourceQueueName = "src-" + UUID.randomUUID().toString().substring(0, 8);
        dlqName = "dlq-" + UUID.randomUUID().toString().substring(0, 8);

        dlqUrl = createQueue(dlqName);
        String dlqArn = String.format("arn:aws:sqs:%s:%s:%s", REGION, ACCOUNT_ID, dlqName);

        CreateQueueRequest createRequest = new CreateQueueRequest(sourceQueueName)
            .withAttributes(Map.of(
                "RedrivePolicy",
                "{\"deadLetterTargetArn\":\"" + dlqArn + "\",\"maxReceiveCount\":\"3\"}",
                "VisibilityTimeout", "0"
            ));
        sourceQueueUrl = sqsClient.createQueue(createRequest).getQueueUrl();
    }

    @Test
    void shouldSendMessageToDLQAfterMaxRetries() {
        sendMessage(sourceQueueUrl, "{\"event\":\"will-fail\",\"id\":\"1\"}");

        for (int i = 0; i < 3; i++) {
            ReceiveMessageResult result = sqsClient.receiveMessage(
                new ReceiveMessageRequest(sourceQueueUrl)
                    .withMaxNumberOfMessages(1)
                    .withWaitTimeSeconds(3));

            if (!result.getMessages().isEmpty()) {
                String receiptHandle = result.getMessages().get(0).getReceiptHandle();
                sqsClient.changeMessageVisibility(
                    new ChangeMessageVisibilityRequest(sourceQueueUrl, receiptHandle, 0));
            }
        }

        ReceiveMessageResult dlqResult = sqsClient.receiveMessage(
            new ReceiveMessageRequest(dlqUrl)
                .withMaxNumberOfMessages(1)
                .withWaitTimeSeconds(5));

        assertEquals(1, dlqResult.getMessages().size(), "Message should be in DLQ after 3 receives");
        String body = dlqResult.getMessages().get(0).getBody();
        assertTrue(body.contains("will-fail"));
    }

    @Test
    void shouldVerifyDLQMessageCount() {
        sendMessage(sourceQueueUrl, "{\"event\":\"fail-1\"}");
        sendMessage(sourceQueueUrl, "{\"event\":\"fail-2\"}");

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 2; j++) {
                ReceiveMessageResult result = sqsClient.receiveMessage(
                    new ReceiveMessageRequest(sourceQueueUrl)
                        .withMaxNumberOfMessages(10)
                        .withWaitTimeSeconds(2));
                for (Message msg : result.getMessages()) {
                    sqsClient.changeMessageVisibility(
                        new ChangeMessageVisibilityRequest(sourceQueueUrl, msg.getReceiptHandle(), 0));
                }
            }
        }

        GetQueueAttributesResult dlqAttrs = sqsClient.getQueueAttributes(
            new GetQueueAttributesRequest(dlqUrl)
                .withAttributeNames("ApproximateNumberOfMessages"));
        int count = Integer.parseInt(dlqAttrs.getAttributes().get("ApproximateNumberOfMessages"));
        assertEquals(2, count, "DLQ should have 2 messages");
    }

    @Test
    void shouldReplayDLQMessage() {
        sendMessage(sourceQueueUrl, "{\"event\":\"replay-me\",\"value\":\"42\"}");

        for (int i = 0; i < 3; i++) {
            ReceiveMessageResult result = sqsClient.receiveMessage(
                new ReceiveMessageRequest(sourceQueueUrl)
                    .withMaxNumberOfMessages(1)
                    .withWaitTimeSeconds(3));
            if (!result.getMessages().isEmpty()) {
                sqsClient.changeMessageVisibility(
                    new ChangeMessageVisibilityRequest(sourceQueueUrl,
                        result.getMessages().get(0).getReceiptHandle(), 0));
            }
        }

        ReceiveMessageResult dlqResult = sqsClient.receiveMessage(
            new ReceiveMessageRequest(dlqUrl)
                .withMaxNumberOfMessages(1)
                .withWaitTimeSeconds(5));
        assertEquals(1, dlqResult.getMessages().size());

        Message dlqMessage = dlqResult.getMessages().get(0);
        String originalBody = dlqMessage.getBody();

        sqsClient.sendMessage(new SendMessageRequest(sourceQueueUrl, originalBody));
        sqsClient.deleteMessage(new DeleteMessageRequest(dlqUrl, dlqMessage.getReceiptHandle()));

        ReceiveMessageResult replayed = sqsClient.receiveMessage(
            new ReceiveMessageRequest(sourceQueueUrl)
                .withMaxNumberOfMessages(1)
                .withWaitTimeSeconds(5));
        assertFalse(replayed.getMessages().isEmpty());
        assertEquals(originalBody, replayed.getMessages().get(0).getBody());

        sqsClient.deleteMessage(new DeleteMessageRequest(sourceQueueUrl,
            replayed.getMessages().get(0).getReceiptHandle()));

        ReceiveMessageResult emptyCheck = sqsClient.receiveMessage(
            new ReceiveMessageRequest(sourceQueueUrl)
                .withMaxNumberOfMessages(1)
                .withWaitTimeSeconds(3));
        assertTrue(emptyCheck.getMessages().isEmpty(), "Queue should be empty after processing replayed message");
    }

    @Test
    void shouldProcessSuccessfullyAfterReplay() {
        sendMessage(sourceQueueUrl, "{\"event\":\"retry-success\",\"id\":\"123\"}");

        for (int i = 0; i < 3; i++) {
            ReceiveMessageResult result = sqsClient.receiveMessage(
                new ReceiveMessageRequest(sourceQueueUrl)
                    .withMaxNumberOfMessages(1)
                    .withWaitTimeSeconds(3));
            if (!result.getMessages().isEmpty()) {
                sqsClient.changeMessageVisibility(
                    new ChangeMessageVisibilityRequest(sourceQueueUrl,
                        result.getMessages().get(0).getReceiptHandle(), 0));
            }
        }

        ReceiveMessageResult dlqResult = sqsClient.receiveMessage(
            new ReceiveMessageRequest(dlqUrl)
                .withMaxNumberOfMessages(1)
                .withWaitTimeSeconds(5));
        assertFalse(dlqResult.getMessages().isEmpty());

        Message dlqMsg = dlqResult.getMessages().get(0);

        sqsClient.sendMessage(new SendMessageRequest(sourceQueueUrl, dlqMsg.getBody()));
        sqsClient.deleteMessage(new DeleteMessageRequest(dlqUrl, dlqMsg.getReceiptHandle()));

        ReceiveMessageResult processResult = sqsClient.receiveMessage(
            new ReceiveMessageRequest(sourceQueueUrl)
                .withMaxNumberOfMessages(1)
                .withWaitTimeSeconds(5));
        assertFalse(processResult.getMessages().isEmpty());

        String receiptHandle = processResult.getMessages().get(0).getReceiptHandle();
        sqsClient.deleteMessage(new DeleteMessageRequest(sourceQueueUrl, receiptHandle));

        GetQueueAttributesResult sourceAttrs = sqsClient.getQueueAttributes(
            new GetQueueAttributesRequest(sourceQueueUrl)
                .withAttributeNames("ApproximateNumberOfMessages"));
        int remaining = Integer.parseInt(sourceAttrs.getAttributes().get("ApproximateNumberOfMessages"));
        assertEquals(0, remaining, "Source queue should be empty after successful processing");
    }

    @Test
    void shouldKeepMessageInDLQUntilExplicitlyRemoved() {
        sendMessage(sourceQueueUrl, "{\"event\":\"persist-in-dlq\"}");

        for (int i = 0; i < 3; i++) {
            ReceiveMessageResult result = sqsClient.receiveMessage(
                new ReceiveMessageRequest(sourceQueueUrl)
                    .withMaxNumberOfMessages(1)
                    .withWaitTimeSeconds(3));
            if (!result.getMessages().isEmpty()) {
                sqsClient.changeMessageVisibility(
                    new ChangeMessageVisibilityRequest(sourceQueueUrl,
                        result.getMessages().get(0).getReceiptHandle(), 0));
            }
        }

        GetQueueAttributesResult dlqAttrsBefore = sqsClient.getQueueAttributes(
            new GetQueueAttributesRequest(dlqUrl)
                .withAttributeNames("ApproximateNumberOfMessages"));
        int beforeDelete = Integer.parseInt(dlqAttrsBefore.getAttributes().get("ApproximateNumberOfMessages"));
        assertTrue(beforeDelete >= 1);

        ReceiveMessageResult dlqMessages = sqsClient.receiveMessage(
            new ReceiveMessageRequest(dlqUrl)
                .withMaxNumberOfMessages(10)
                .withWaitTimeSeconds(5));

        for (Message msg : dlqMessages.getMessages()) {
            sqsClient.deleteMessage(new DeleteMessageRequest(dlqUrl, msg.getReceiptHandle()));
        }

        GetQueueAttributesResult dlqAttrsAfter = sqsClient.getQueueAttributes(
            new GetQueueAttributesRequest(dlqUrl)
                .withAttributeNames("ApproximateNumberOfMessages"));
        int afterDelete = Integer.parseInt(dlqAttrsAfter.getAttributes().get("ApproximateNumberOfMessages"));
        assertEquals(dlqMessages.getMessages().size(), beforeDelete - afterDelete);
    }

    @Test
    void shouldHandleRedrivePolicyWithMaxReceiveCount() {
        String customDlqName = "custom-dlq-" + UUID.randomUUID().toString().substring(0, 8);
        String customDlqUrl = createQueue(customDlqName);
        String customDlqArn = String.format("arn:aws:sqs:%s:%s:%s", REGION, ACCOUNT_ID, customDlqName);

        String customQueueName = "custom-src-" + UUID.randomUUID().toString().substring(0, 8);
        CreateQueueRequest customRequest = new CreateQueueRequest(customQueueName)
            .withAttributes(Map.of(
                "RedrivePolicy",
                "{\"deadLetterTargetArn\":\"" + customDlqArn + "\",\"maxReceiveCount\":\"1\"}",
                "VisibilityTimeout", "0"
            ));
        String customQueueUrl = sqsClient.createQueue(customRequest).getQueueUrl();

        sendMessage(customQueueUrl, "{\"event\":\"single-retry\"}");

        ReceiveMessageResult result = sqsClient.receiveMessage(
            new ReceiveMessageRequest(customQueueUrl)
                .withMaxNumberOfMessages(1)
                .withWaitTimeSeconds(3));
        assertFalse(result.getMessages().isEmpty());

        sqsClient.changeMessageVisibility(
            new ChangeMessageVisibilityRequest(customQueueUrl,
                result.getMessages().get(0).getReceiptHandle(), 0));

        ReceiveMessageResult dlqResult = sqsClient.receiveMessage(
            new ReceiveMessageRequest(customDlqUrl)
                .withMaxNumberOfMessages(1)
                .withWaitTimeSeconds(5));
        assertEquals(1, dlqResult.getMessages().size(), "Message should go to DLQ after single failed receive");
    }
}
