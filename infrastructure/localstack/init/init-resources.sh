#!/bin/bash
set -euo pipefail

AWS="aws --endpoint-url=http://localhost:4566 --region=us-east-1"
WAIT_RETRIES=30
SLEEP_SEC=2

echo "=== CertiFlow LocalStack Initialization ==="

wait_for_localstack() {
    local retries=0
    until curl -s http://localhost:4566/_localstack/health > /dev/null 2>&1; do
        retries=$((retries + 1))
        if [ "$retries" -ge "$WAIT_RETRIES" ]; then
            echo "ERROR: LocalStack not ready after $WAIT_RETRIES retries"
            exit 1
        fi
        echo "Waiting for LocalStack... ($retries/$WAIT_RETRIES)"
        sleep "$SLEEP_SEC"
    done
    echo "LocalStack is ready"
}

wait_for_localstack

# ============================================================
# S3 Buckets
# ============================================================
echo "--- Creating S3 Buckets ---"
$AWS s3 mb s3://certiflow-local-documents 2>/dev/null || echo "Bucket certiflow-local-documents already exists"
$AWS s3 mb s3://certiflow-local-audit 2>/dev/null || echo "Bucket certiflow-local-audit already exists"

# ============================================================
# DynamoDB Tables
# ============================================================
echo "--- Creating DynamoDB Tables ---"
$AWS dynamodb create-table \
    --table-name certiflow-main \
    --attribute-definitions \
        AttributeName=PK,AttributeType=S \
        AttributeName=SK,AttributeType=S \
        AttributeName=GSI1PK,AttributeType=S \
        AttributeName=GSI1SK,AttributeType=S \
        AttributeName=GSI2PK,AttributeType=S \
        AttributeName=GSI2SK,AttributeType=S \
        AttributeName=GSI3PK,AttributeType=S \
        AttributeName=GSI3SK,AttributeType=S \
        AttributeName=GSI4PK,AttributeType=S \
        AttributeName=GSI4SK,AttributeType=S \
    --key-schema \
        AttributeName=PK,KeyType=HASH \
        AttributeName=SK,KeyType=RANGE \
    --billing-mode PAY_PER_REQUEST \
    --global-secondary-indexes \
        "[
            {
                \"IndexName\": \"GSI1-Status\",
                \"KeySchema\": [
                    {\"AttributeName\": \"GSI1PK\", \"KeyType\": \"HASH\"},
                    {\"AttributeName\": \"GSI1SK\", \"KeyType\": \"RANGE\"}
                ],
                \"Projection\": {\"ProjectionType\": \"ALL\"}
            },
            {
                \"IndexName\": \"GSI2-Email\",
                \"KeySchema\": [
                    {\"AttributeName\": \"GSI2PK\", \"KeyType\": \"HASH\"},
                    {\"AttributeName\": \"GSI2SK\", \"KeyType\": \"RANGE\"}
                ],
                \"Projection\": {\"ProjectionType\": \"ALL\"}
            },
            {
                \"IndexName\": \"GSI3-Expiration\",
                \"KeySchema\": [
                    {\"AttributeName\": \"GSI3PK\", \"KeyType\": \"HASH\"},
                    {\"AttributeName\": \"GSI3SK\", \"KeyType\": \"RANGE\"}
                ],
                \"Projection\": {\"ProjectionType\": \"ALL\"}
            },
            {
                \"IndexName\": \"GSI4-TenantDate\",
                \"KeySchema\": [
                    {\"AttributeName\": \"GSI4PK\", \"KeyType\": \"HASH\"},
                    {\"AttributeName\": \"GSI4SK\", \"KeyType\": \"RANGE\"}
                ],
                \"Projection\": {\"ProjectionType\": \"ALL\"}
            }
        ]" 2>/dev/null || echo "Table certiflow-main already exists"

# ============================================================
# SQS Queues with DLQs
# ============================================================
echo "--- Creating SQS Queues ---"

create_queue_with_dlq() {
    local queue_name="$1"
    local dlq_name="${queue_name}-dlq"

    local dlq_url=$($AWS sqs create-queue --queue-name "$dlq_name" --query 'QueueUrl' --output text 2>/dev/null || true)
    if [ -z "$dlq_url" ]; then
        dlq_url=$($AWS sqs get-queue-url --queue-name "$dlq_name" --query 'QueueUrl' --output text)
    fi
    local dlq_arn=$($AWS sqs get-queue-attributes --queue-url "$dlq_url" --attribute-names QueueArn --query 'Attributes.QueueArn' --output text)

    local redrive_policy="{\"deadLetterTargetArn\": \"$dlq_arn\", \"maxReceiveCount\": \"3\"}"
    local queue_url=$($AWS sqs create-queue \
        --queue-name "$queue_name" \
        --attributes "{\"RedrivePolicy\": \"$redrive_policy\"}" \
        --query 'QueueUrl' --output text 2>/dev/null || true)
    if [ -z "$queue_url" ]; then
        queue_url=$($AWS sqs get-queue-url --queue-name "$queue_name" --query 'QueueUrl' --output text)
        $AWS sqs set-queue-attributes --queue-url "$queue_url" --attributes "{\"RedrivePolicy\": \"$redrive_policy\"}"
    fi

    echo "  Created: $queue_name -> DLQ: $dlq_name"
}

create_queue_with_dlq "certiflow-document-processing-queue"
create_queue_with_dlq "certiflow-notification-queue"
create_queue_with_dlq "certiflow-audit-queue"
create_queue_with_dlq "certiflow-compliance-queue"

# ============================================================
# EventBridge
# ============================================================
echo "--- Creating EventBridge Event Bus ---"
$AWS events create-event-bus --name certiflow-events 2>/dev/null || echo "Event bus certiflow-events already exists"

echo "--- Creating EventBridge Rules ---"
$AWS events put-rule \
    --name certiflow-s3-object-created \
    --event-bus-name certiflow-events \
    --event-pattern '{"source": ["aws.s3"], "detail-type": ["Object Created"], "detail": {"bucket": {"name": ["certiflow-local-documents"]}}}' \
    --state ENABLED 2>/dev/null || echo "Rule certiflow-s3-object-created already exists"

$AWS events put-rule \
    --name certiflow-document-status-change \
    --event-bus-name certiflow-events \
    --event-pattern '{"source": ["certiflow.document"], "detail-type": ["Status Change"]}' \
    --state ENABLED 2>/dev/null || echo "Rule certiflow-document-status-change already exists"

# ============================================================
# SNS Topics
# ============================================================
echo "--- Creating SNS Topics ---"
$AWS sns create-topic --name certiflow-alerts 2>/dev/null || echo "Topic certiflow-alerts already exists"

# ============================================================
# SES Identities
# ============================================================
echo "--- Configuring SES ---"
$AWS ses verify-domain-identity --domain certiflow.local 2>/dev/null || echo "Domain certiflow.local already verified"
$AWS ses verify-email-identity --email-address noreply@certiflow.local 2>/dev/null || echo "Email noreply@certiflow.local already verified"

# ============================================================
# Secrets Manager
# ============================================================
echo "--- Creating Secrets Manager Secrets ---"
$AWS secretsmanager create-secret \
    --name certiflow/local/jwt-secret \
    --secret-string '{"secret": "local-jwt-secret-key-change-in-production-2024"}' \
    2>/dev/null || echo "Secret certiflow/local/jwt-secret already exists"

$AWS secretsmanager create-secret \
    --name certiflow/local/db-config \
    --secret-string '{"host": "localhost", "port": 4566, "region": "us-east-1"}' \
    2>/dev/null || echo "Secret certiflow/local/db-config already exists"

# ============================================================
# Lambda Functions (placeholder)
# ============================================================
echo "--- Creating Lambda Functions ---"

create_lambda() {
    local name="$1"
    local handler="$2"

    local zip_file="/tmp/${name}.zip"
    if [ ! -f "$zip_file" ]; then
        mkdir -p /tmp/lambda-build
        cat > /tmp/lambda-build/index.js <<LAMBDA_EOF
exports.handler = async (event) => {
    console.log('Processing event:', JSON.stringify(event, null, 2));
    return { statusCode: 200, body: JSON.stringify({ message: 'OK' }) };
};
LAMBDA_EOF
        cd /tmp/lambda-build && zip -q "$zip_file" index.js && rm -rf /tmp/lambda-build
    fi

    $AWS lambda create-function \
        --function-name "$name" \
        --runtime nodejs18.x \
        --role arn:aws:iam::000000000000:role/lambda-role \
        --handler "$handler" \
        --zip-file "fileb://$zip_file" \
        --environment "Variables={AWS_ENDPOINT_URL=http://localhost:4566}" \
        2>/dev/null || echo "Lambda $name already exists"
}

create_lambda "certiflow-document-processor" "index.handler"
create_lambda "certiflow-compliance-checker" "index.handler"
create_lambda "certiflow-expiration-scanner" "index.handler"
create_lambda "certiflow-audit-logger" "index.handler"

# ============================================================
# S3 EventBridge Notifications
# ============================================================
echo "--- Enabling S3 EventBridge Notifications ---"
$AWS s3api put-bucket-notification-configuration \
    --bucket certiflow-local-documents \
    --notification-configuration '{"EventBridgeConfiguration": {}}' \
    2>/dev/null || echo "Failed to set EventBridge notifications on certiflow-local-documents"

echo "=== CertiFlow LocalStack initialization complete ==="
