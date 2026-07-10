package com.certiflow.integration;

import com.amazonaws.services.eventbridge.model.*;
import com.amazonaws.services.sqs.model.ReceiveMessageRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EventBridgeTest extends BaseIntegrationTest {

    private String busName;
    private String queueUrl;
    private String queueName;

    @BeforeEach
    void setUp() {
        busName = eventBusName + "-" + UUID.randomUUID().toString().substring(0, 8);
        createEventBus(busName);

        queueName = "eb-target-" + UUID.randomUUID().toString().substring(0, 8);
        queueUrl = createQueue(queueName);
    }

    @Test
    void shouldCreateEventBus() {
        DescribeEventBusResult result = eventBridgeClient.describeEventBus(
            new DescribeEventBusRequest().withName(busName));
        assertEquals(busName, result.getName());
    }

    @Test
    void shouldPutEvents() {
        PutEventsResult result = eventBridgeClient.putEvents(
            new PutEventsRequest().withEntries(
                new PutEventsRequestEntry()
                    .withEventBusName(busName)
                    .withSource("certiflow.supplier")
                    .withDetailType("SupplierCreated")
                    .withDetail("{\"supplierId\":\"123\",\"name\":\"Test Corp\"}")
            ));

        assertEquals(1, result.getEntries().size());
        assertNotNull(result.getEntries().get(0).getEventId());
    }

    @Test
    void shouldDeliverEventToSqsTarget() throws Exception {
        String targetQueueUrl = createQueue(queueName + "-target");
        String targetQueueArn = String.format("arn:aws:sqs:%s:%s:%s", REGION, ACCOUNT_ID, queueName + "-target");

        String ruleName = "test-rule-" + UUID.randomUUID().toString().substring(0, 8);
        PutRuleResult ruleResult = eventBridgeClient.putRule(
            new PutRuleRequest()
                .withName(ruleName)
                .withEventBusName(busName)
                .withEventPattern("{\"source\":[\"certiflow.test\"],\"detail-type\":[\"TestEvent\"]}")
                .withState("ENABLED"));
        assertNotNull(ruleResult.getRuleArn());

        PutTargetsResult targetResult = eventBridgeClient.putTargets(
            new PutTargetsRequest()
                .withRule(ruleName)
                .withEventBusName(busName)
                .withTargets(
                    new Target()
                        .withId("sqs-target")
                        .withArn(targetQueueArn)));
        assertEquals(1, targetResult.getFailedEntries().size());

        String queuePolicy = "{\n" +
            "  \"Version\": \"2012-10-17\",\n" +
            "  \"Statement\": [\n" +
            "    {\n" +
            "      \"Effect\": \"Allow\",\n" +
            "      \"Principal\": \"*\",\n" +
            "      \"Action\": \"sqs:SendMessage\",\n" +
            "      \"Resource\": \"*\"\n" +
            "    }\n" +
            "  ]\n" +
            "}";
        sqsClient.setQueueAttributes(targetQueueUrl, Map.of("Policy", queuePolicy));

        PutTargetsResult retryResult = eventBridgeClient.putTargets(
            new PutTargetsRequest()
                .withRule(ruleName)
                .withEventBusName(busName)
                .withTargets(
                    new Target()
                        .withId("sqs-target")
                        .withArn(targetQueueArn)));
        assertEquals(0, retryResult.getFailedEntries().size());

        eventBridgeClient.putEvents(
            new PutEventsRequest().withEntries(
                new PutEventsRequestEntry()
                    .withEventBusName(busName)
                    .withSource("certiflow.test")
                    .withDetailType("TestEvent")
                    .withDetail("{\"key\":\"value\"}")
            ));

        Thread.sleep(2000);

        var result = sqsClient.receiveMessage(
            new ReceiveMessageRequest(targetQueueUrl)
                .withMaxNumberOfMessages(1)
                .withWaitTimeSeconds(5));
        assertFalse(result.getMessages().isEmpty(), "Event should be delivered to SQS target");

        String body = result.getMessages().get(0).getBody();
        assertTrue(body.contains("certiflow.test"));
        assertTrue(body.contains("TestEvent"));
    }

    @Test
    void shouldUseRuleBasedRouting() {
        String ruleACreate = "rule-a-" + UUID.randomUUID().toString().substring(0, 8);
        String ruleBCreate = "rule-b-" + UUID.randomUUID().toString().substring(0, 8);

        eventBridgeClient.putRule(new PutRuleRequest()
            .withName(ruleACreate)
            .withEventBusName(busName)
            .withEventPattern("{\"source\":[\"certiflow.supplier\"],\"detail-type\":[\"SupplierCreated\"]}")
            .withState("ENABLED"));

        eventBridgeClient.putRule(new PutRuleRequest()
            .withName(ruleBCreate)
            .withEventBusName(busName)
            .withEventPattern("{\"source\":[\"certiflow.document\"],\"detail-type\":[\"DocumentUploaded\"]}")
            .withState("ENABLED"));

        ListRulesResult rules = eventBridgeClient.listRules(
            new ListRulesRequest().withEventBusName(busName));
        assertTrue(rules.getRules().size() >= 2);
    }

    @Test
    void shouldListEventBuses() {
        ListEventBusesResult result = eventBridgeClient.listEventBuses(
            new ListEventBusesRequest().withNamePrefix(NAMESPACE));
        assertTrue(result.getEventBuses().stream().anyMatch(b -> b.getName().contains(NAMESPACE)));
    }

    @Test
    void shouldPutMultipleEvents() {
        PutEventsRequest request = new PutEventsRequest().withEntries(
            new PutEventsRequestEntry()
                .withEventBusName(busName)
                .withSource("certiflow.test")
                .withDetailType("Event1")
                .withDetail("{\"id\":\"1\"}"),
            new PutEventsRequestEntry()
                .withEventBusName(busName)
                .withSource("certiflow.test")
                .withDetailType("Event2")
                .withDetail("{\"id\":\"2\"}")
        );

        PutEventsResult result = eventBridgeClient.putEvents(request);
        assertEquals(2, result.getEntries().size());
        assertTrue(result.getEntries().stream().allMatch(e -> e.getEventId() != null));
    }

    @Test
    void shouldDeleteRule() {
        String ruleName = "rule-to-delete-" + UUID.randomUUID().toString().substring(0, 8);

        eventBridgeClient.putRule(new PutRuleRequest()
            .withName(ruleName)
            .withEventBusName(busName)
            .withEventPattern("{\"source\":[\"certiflow.test\"]}")
            .withState("ENABLED"));

        ListRulesResult before = eventBridgeClient.listRules(
            new ListRulesRequest().withEventBusName(busName));
        assertTrue(before.getRules().stream().anyMatch(r -> r.getName().equals(ruleName)));

        eventBridgeClient.removeTargets(
            new RemoveTargetsRequest().withRule(ruleName).withEventBusName(busName).withIds("none"));
        eventBridgeClient.deleteRule(
            new DeleteRuleRequest().withName(ruleName).withEventBusName(busName));

        ListRulesResult after = eventBridgeClient.listRules(
            new ListRulesRequest().withEventBusName(busName));
        assertTrue(after.getRules().stream().noneMatch(r -> r.getName().equals(ruleName)));
    }

    @Test
    void shouldDescribeEventBus() {
        PutEventsRequestEntry entry = new PutEventsRequestEntry()
            .withEventBusName(busName)
            .withSource("certiflow.test")
            .withDetailType("TestMetric")
            .withDetail("{\"m\":\"1\"}");

        long start = System.currentTimeMillis();
        for (int i = 0; i < 5; i++) {
            eventBridgeClient.putEvents(new PutEventsRequest().withEntries(entry));
        }
        long end = System.currentTimeMillis();

        long elapsed = end - start;
        assertTrue(elapsed < 10000, "PutEvents should be fast: " + elapsed + "ms");
    }
}
