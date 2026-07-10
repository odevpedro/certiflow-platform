package com.certiflow.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.amazonaws.services.lambda.runtime.events.SQSEvent.SQSMessage;
import com.certiflow.config.LambdaConfig;
import com.certiflow.service.TemplateEngine;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.*;
import software.amazon.awssdk.services.sqs.SqsClient;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

public class NotificationHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {

    private static final Logger log = LoggerFactory.getLogger(NotificationHandler.class);

    private static final int MAX_ATTEMPTS = 3;
    private static final Set<String> SUPPORTED_TEMPLATES = Set.of(
            "user-invitation", "supplier-invitation", "document-received",
            "document-approved", "document-rejected", "document-expiring",
            "document-expired", "supplier-blocked", "task-assigned", "quota-warning"
    );

    private final DynamoDbClient dynamoDb;
    private final SesClient ses;
    private final SqsClient sqs;
    private final ObjectMapper mapper;
    private final TemplateEngine templateEngine;
    private final String notificationsTable;
    private final String fromAddress;
    private final boolean localDev;
    private final int maxAttempts;

    public NotificationHandler() {
        var config = LambdaConfig.load();
        this.dynamoDb = config.dynamoDbClient();
        this.ses = config.sesClient();
        this.sqs = config.sqsClient();
        this.mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        this.templateEngine = new TemplateEngine();
        this.notificationsTable = envOrDefault("NOTIFICATIONS_TABLE", "certiflow-notifications");
        this.fromAddress = envOrDefault("FROM_EMAIL_ADDRESS", "noreply@certiflow.com");
        this.localDev = "true".equals(envOrDefault("LOCAL_DEV", "false"));
        this.maxAttempts = Integer.parseInt(envOrDefault("MAX_NOTIFICATION_ATTEMPTS", String.valueOf(MAX_ATTEMPTS)));
    }

    @Override
    public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
        log.info("Processing {} notification messages", event.getRecords().size());

        var batchResponse = new SQSBatchResponse();
        var failedMessageIds = new ArrayList<SQSBatchResponse.BatchItemFailure>();

        for (var record : event.getRecords()) {
            try {
                processRecord(record);
            } catch (Exception e) {
                log.error("Failed to process message {}: {}", record.getMessageId(), e.getMessage(), e);
                failedMessageIds.add(new SQSBatchResponse.BatchItemFailure(record.getMessageId()));
            }
        }

        batchResponse.setBatchItemFailures(failedMessageIds);
        log.info("Processed {} messages, {} failures",
                event.getRecords().size(), failedMessageIds.size());

        return batchResponse;
    }

    void processRecord(SQSMessage record) {
        var body = record.getBody();
        log.info("Processing notification: {}", body);

        JsonNode notification;
        try {
            notification = mapper.readTree(body);
        } catch (Exception e) {
            log.error("Invalid notification JSON: {}", e.getMessage());
            return;
        }

        var notificationId = getNodeText(notification, "notificationId",
                UUID.randomUUID().toString());
        var type = getNodeText(notification, "type", "");
        var recipient = getNodeText(notification, "recipient", "");
        var templateName = getNodeText(notification, "template", type);

        var variablesNode = notification.get("variables");
        var variables = new HashMap<String, String>();
        if (variablesNode != null && variablesNode.isObject()) {
            var fields = variablesNode.fields();
            fields.forEachRemaining(e -> variables.put(e.getKey(), getTextOrEmpty(e.getValue())));
        }
        variables.putIfAbsent("recipient", recipient);

        if (!SUPPORTED_TEMPLATES.contains(templateName)) {
            log.warn("Unsupported template: {}", templateName);
            createNotificationRecord(notificationId, type, recipient, templateName,
                    "FAILED", "Unsupported template: " + templateName);
            return;
        }

        if (isDuplicate(notificationId)) {
            log.info("Duplicate notification {}, skipping", notificationId);
            return;
        }

        try {
            var htmlBody = renderTemplate(templateName, variables, true);
            var textBody = renderTemplate(templateName, variables, false);

            if (localDev) {
                log.info("LOCAL DEV - Would send email to: {} | Subject: {} | Body:\n{}",
                        recipient, getSubject(templateName, variables), textBody);
            } else {
                sendEmail(recipient, getSubject(templateName, variables), htmlBody, textBody);
            }

            createNotificationRecord(notificationId, type, recipient, templateName,
                    "DELIVERED", null);
            log.info("Notification {} delivered to {}", notificationId, recipient);

        } catch (Exception e) {
            log.error("Failed to send notification {}: {}", notificationId, e.getMessage(), e);
            handleFailure(notificationId, type, recipient, templateName, variables, e.getMessage(), record);
        }
    }

    void sendEmail(String to, String subject, String htmlBody, String textBody) {
        var dest = Destination.builder()
                .toAddresses(to)
                .build();

        var content = Content.builder()
                .data(subject)
                .charset("UTF-8")
                .build();

        var htmlContent = Content.builder()
                .data(htmlBody)
                .charset("UTF-8")
                .build();

        var textContent = Content.builder()
                .data(textBody)
                .charset("UTF-8")
                .build();

        var body = Body.builder()
                .html(htmlContent)
                .text(textContent)
                .build();

        var message = Message.builder()
                .subject(content)
                .body(body)
                .build();

        var request = SendEmailRequest.builder()
                .source(fromAddress)
                .destination(dest)
                .message(message)
                .build();

        ses.sendEmail(request);
        log.info("Email sent to {} with subject '{}'", to, subject);
    }

    String renderTemplate(String templateName, Map<String, String> variables, boolean html) {
        var template = getTemplateContent(templateName, html);
        return templateEngine.render(template, variables);
    }

    String getTemplateContent(String templateName, boolean html) {
        if (html) {
            return getHtmlTemplate(templateName);
        }
        return getTextTemplate(templateName);
    }

    String getSubject(String templateName, Map<String, String> variables) {
        var subject = switch (templateName) {
            case "user-invitation" -> "Welcome to CertiFlow - Complete Your Registration";
            case "supplier-invitation" -> "You've Been Invited to CertiFlow";
            case "document-received" -> "New Document Received for Review";
            case "document-approved" -> "Your Document Has Been Approved";
            case "document-rejected" -> "Your Document Requires Changes";
            case "document-expiring" -> "Document Expiring Soon";
            case "document-expired" -> "Document Has Expired";
            case "supplier-blocked" -> "Supplier Account Blocked";
            case "task-assigned" -> "New Review Task Assigned";
            case "quota-warning" -> "Storage Quota Warning";
            default -> "CertiFlow Notification";
        };
        return templateEngine.render(subject, variables);
    }

    String getHtmlTemplate(String templateName) {
        return """
                <!DOCTYPE html>
                <html>
                <head><meta charset="UTF-8"><style>
                    body { font-family: Arial, Helvetica, sans-serif; margin: 0; padding: 0; background-color: #f4f4f4; }
                    .container { max-width: 600px; margin: 20px auto; background: #ffffff; border-radius: 8px; overflow: hidden; box-shadow: 0 2px 4px rgba(0,0,0,0.1); }
                    .header { background: #1a73e8; color: #ffffff; padding: 24px 32px; }
                    .header h1 { margin: 0; font-size: 22px; font-weight: 600; }
                    .body { padding: 32px; color: #333333; line-height: 1.6; }
                    .button { display: inline-block; padding: 12px 24px; background: #1a73e8; color: #ffffff; text-decoration: none; border-radius: 4px; font-weight: 500; }
                    .footer { padding: 16px 32px; background: #f8f9fa; color: #666666; font-size: 12px; text-align: center; border-top: 1px solid #e0e0e0; }
                    .warning { background: #fff3cd; border: 1px solid #ffc107; color: #856404; padding: 12px; border-radius: 4px; margin: 16px 0; }
                    .success { background: #d4edda; border: 1px solid #28a745; color: #155724; padding: 12px; border-radius: 4px; margin: 16px 0; }
                    .info { background: #d1ecf1; border: 1px solid #17a2b8; color: #0c5460; padding: 12px; border-radius: 4px; margin: 16px 0; }
                </style></head>
                <body>
                <div class="container">
                    <div class="header"><h1>CertiFlow</h1></div>
                    <div class="body">
                        """ + getTemplateBody(templateName, true) + """
                    </div>
                    <div class="footer">
                        <p>This is an automated message from CertiFlow. Please do not reply directly.</p>
                        <p>&copy; 2026 CertiFlow. All rights reserved.</p>
                    </div>
                </div>
                </body>
                </html>
                """;
    }

    String getTextTemplate(String templateName) {
        return getTemplateBody(templateName, false)
                .replaceAll("<[^>]+>", "")
                .replaceAll("\\s+", " ")
                .trim();
    }

    String getTemplateBody(String templateName, boolean html) {
        var br = html ? "<br>" : "\n";
        var pOpen = html ? "<p>" : "";
        var pClose = html ? "</p>" : "\n";
        var strongOpen = html ? "<strong>" : "";
        var strongClose = html ? "</strong>" : "";

        return switch (templateName) {
            case "user-invitation" -> """
                    %sWelcome to CertiFlow!%s%s
                    You have been invited to join the CertiFlow platform. Please click the button below to complete your registration and set up your account.%s
                    %s<a class="button" href="{{invitationLink}}">Accept Invitation</a>%s
                    %sThis invitation expires on {{expirationDate}}.%s
                    """.formatted(strongOpen, strongClose, br, br, pOpen, pClose, br, br);

            case "supplier-invitation" -> """
                    %sSupplier Invitation%s%s
                    You have been invited by {{invitedBy}} to register as a supplier on CertiFlow.%s
                    %s<a class="button" href="{{invitationLink}}">Register as Supplier</a>%s
                    %sOrganization: {{organizationName}}%s
                    """.formatted(strongOpen, strongClose, br, br, pOpen, pClose, br, br);

            case "document-received" -> """
                    %sNew Document Received%s%s
                    A new document has been uploaded and is pending review.%s
                    %sDocument: {{documentName}}%s
                    %sSupplier: {{supplierName}}%s
                    %s<a class="button" href="{{reviewLink}}">Review Document</a>%s
                    """.formatted(strongOpen, strongClose, br, br, pOpen, pClose, br, br, pOpen, pClose, br, br);

            case "document-approved" -> """
                    %sDocument Approved%s%s
                    Your document has been reviewed and approved.%s
                    %sDocument: {{documentName}}%s
                    %sReviewed by: {{reviewerName}}%s
                    """.formatted(strongOpen, strongClose, br, br, pOpen, pClose, br, br);

            case "document-rejected" -> """
                    %sDocument Requires Changes%s%s
                    Your document was reviewed and requires modifications.%s
                    %sDocument: {{documentName}}%s
                    %sReason: {{rejectionReason}}%s
                    %s<a class="button" href="{{resubmitLink}}">Resubmit Document</a>%s
                    """.formatted(strongOpen, strongClose, br, br, pOpen, pClose, br, br, pOpen, pClose, br, br);

            case "document-expiring" -> """
                    <div class="warning">%sDocument Expiring Soon%s</div>%s
                    The following document will expire in {{daysRemaining}} day(s):%s
                    %sDocument: {{documentName}}%s
                    %sExpiration Date: {{expirationDate}}%s
                    %sPlease upload a renewed version before the expiration date.%s
                    """.formatted(strongOpen, strongClose, br, br, pOpen, pClose, br, br, br);

            case "document-expired" -> """
                    <div class="warning">%sDocument Expired%s</div>%s
                    The following document has expired:%s
                    %sDocument: {{documentName}}%s
                    %sExpiration Date: {{expirationDate}}%s
                    %sPlease upload a new version immediately to maintain compliance.%s
                    """.formatted(strongOpen, strongClose, br, br, pOpen, pClose, br, br, br);

            case "supplier-blocked" -> """
                    <div class="warning">%sSupplier Account Blocked%s</div>%s
                    Your supplier account has been blocked due to non-compliance.%s
                    %sReason: {{blockReason}}%s
                    %sPlease contact support to resolve this issue.%s
                    """.formatted(strongOpen, strongClose, br, br, pOpen, pClose, br, br);

            case "task-assigned" -> """
                    %sNew Review Task Assigned%s%s
                    A document review task has been assigned to you.%s
                    %sDocument: {{documentName}}%s
                    %sPriority: {{priority}}%s
                    %s<a class="button" href="{{reviewLink}}">Open Task</a>%s
                    """.formatted(strongOpen, strongClose, br, br, pOpen, pClose, br, br, pOpen, pClose, br, br);

            case "quota-warning" -> """
                    <div class="warning">%sStorage Quota Warning%s</div>%s
                    Your organization is approaching the storage quota limit.%s
                    %sCurrent Usage: {{currentUsage}}%s
                    %sQuota Limit: {{quotaLimit}}%s
                    %sPlease consider archiving old documents to free up space.%s
                    """.formatted(strongOpen, strongClose, br, br, pOpen, pClose, br, br, br);

            default -> """
                    %sNotification%s%s
                    {{message}}%s
                    """.formatted(strongOpen, strongClose, br, br);
        };
    }

    boolean isDuplicate(String notificationId) {
        try {
            var request = GetItemRequest.builder()
                    .tableName(notificationsTable)
                    .key(Map.of(
                            "notificationId", AttributeValue.builder().s(notificationId).build()
                    ))
                    .projectionExpression("notificationStatus")
                    .build();
            var response = dynamoDb.getItem(request);
            if (response.hasItem()) {
                var status = response.item().get("notificationStatus");
                return status != null && ("DELIVERED".equals(status.s()) || "SENT".equals(status.s()));
            }
            return false;
        } catch (Exception e) {
            log.warn("Dedup check failed for {}: {}", notificationId, e.getMessage());
            return false;
        }
    }

    void createNotificationRecord(String notificationId, String type, String recipient,
                                   String templateName, String status, String errorMessage) {
        try {
            var now = Instant.now();
            var item = new HashMap<String, AttributeValue>();
            item.put("notificationId", AttributeValue.builder().s(notificationId).build());
            item.put("type", AttributeValue.builder().s(type != null ? type : "").build());
            item.put("recipient", AttributeValue.builder().s(recipient != null ? recipient : "").build());
            item.put("templateName", AttributeValue.builder().s(templateName).build());
            item.put("notificationStatus", AttributeValue.builder().s(status).build());
            item.put("attempts", AttributeValue.builder().n("1").build());
            item.put("createdAt", AttributeValue.builder().s(now.toString()).build());
            item.put("updatedAt", AttributeValue.builder().s(now.toString()).build());

            if (errorMessage != null) {
                item.put("errorMessage", AttributeValue.builder().s(errorMessage).build());
            }

            var request = PutItemRequest.builder()
                    .tableName(notificationsTable)
                    .item(item)
                    .build();
            dynamoDb.putItem(request);
        } catch (Exception e) {
            log.error("Failed to create notification record: {}", e.getMessage(), e);
        }
    }

    void updateNotificationRecord(String notificationId, String status, int attempts, String errorMessage) {
        try {
            var updateExpr = "SET notificationStatus = :s, attempts = :a, updatedAt = :ua";
            var values = new HashMap<String, AttributeValue>();
            values.put(":s", AttributeValue.builder().s(status).build());
            values.put(":a", AttributeValue.builder().n(String.valueOf(attempts)).build());
            values.put(":ua", AttributeValue.builder().s(Instant.now().toString()).build());

            var names = new HashMap<String, String>();

            if (errorMessage != null) {
                updateExpr += ", errorMessage = :em";
                values.put(":em", AttributeValue.builder().s(errorMessage).build());
            }

            var request = UpdateItemRequest.builder()
                    .tableName(notificationsTable)
                    .key(Map.of(
                            "notificationId", AttributeValue.builder().s(notificationId).build()
                    ))
                    .updateExpression(updateExpr)
                    .expressionAttributeValues(values)
                    .expressionAttributeNames(names)
                    .build();
            dynamoDb.updateItem(request);
        } catch (Exception e) {
            log.error("Failed to update notification record: {}", e.getMessage(), e);
        }
    }

    void handleFailure(String notificationId, String type, String recipient,
                        String templateName, Map<String, String> variables,
                        String errorMessage, SQSMessage record) {
        int attempts = 1;
        try {
            var attr = record.getAttributes();
            if (attr != null && attr.containsKey("ApproximateReceiveCount")) {
                attempts = Integer.parseInt(attr.get("ApproximateReceiveCount"));
            }
        } catch (Exception e) {
            log.warn("Could not parse receive count");
        }

        if (attempts >= maxAttempts) {
            log.warn("Notification {} failed after {} attempts, giving up", notificationId, attempts);
            createNotificationRecord(notificationId, type, recipient, templateName,
                    "FAILED", errorMessage);
            updateNotificationRecord(notificationId, "FAILED", attempts, errorMessage);
        } else {
            createNotificationRecord(notificationId, type, recipient, templateName,
                    "PENDING_RETRY", errorMessage);
            log.info("Notification {} will be retried (attempt {}/{})",
                    notificationId, attempts, maxAttempts);
        }
    }

    String getNodeText(JsonNode node, String field, String def) {
        var val = node.get(field);
        return val != null ? val.asText() : def;
    }

    String getTextOrEmpty(JsonNode node) {
        return node != null ? node.asText("") : "";
    }

    private static String envOrDefault(String key, String def) {
        var val = System.getenv(key);
        return val != null ? val : def;
    }

    public static class SQSBatchResponse {
        private List<BatchItemFailure> batchItemFailures = new ArrayList<>();

        public List<BatchItemFailure> getBatchItemFailures() {
            return batchItemFailures;
        }

        public void setBatchItemFailures(List<BatchItemFailure> batchItemFailures) {
            this.batchItemFailures = batchItemFailures;
        }

        public static class BatchItemFailure {
            private String itemIdentifier;

            public BatchItemFailure() {}

            public BatchItemFailure(String itemIdentifier) {
                this.itemIdentifier = itemIdentifier;
            }

            public String getItemIdentifier() {
                return itemIdentifier;
            }

            public void setItemIdentifier(String itemIdentifier) {
                this.itemIdentifier = itemIdentifier;
            }
        }
    }
}
