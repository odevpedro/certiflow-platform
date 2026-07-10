variable "env" {
  description = "Environment name"
  type        = string
  default     = "local"
}

variable "aws_region" {
  description = "AWS region"
  type        = string
  default     = "us-east-1"
}

variable "localstack_endpoint" {
  description = "LocalStack endpoint URL"
  type        = string
  default     = "http://localhost:4566"
}

variable "lambda_memory_size" {
  description = "Memory size for Lambda functions in MB"
  type        = number
  default     = 256
}

variable "lambda_timeout" {
  description = "Timeout for Lambda functions in seconds"
  type        = number
  default     = 60
}

variable "lambda_runtime" {
  description = "Lambda runtime"
  type        = string
  default     = "java21"
}

variable "lambda_architectures" {
  description = "Lambda architectures"
  type        = list(string)
  default     = ["x86_64"]
}

variable "sqs_visibility_timeout" {
  description = "Visibility timeout for SQS queues in seconds"
  type        = number
  default     = 120
}

variable "sqs_message_retention" {
  description = "Message retention period for SQS queues in seconds"
  type        = number
  default     = 86400
}

variable "sqs_max_receive_count" {
  description = "Maximum receive count before sending to DLQ"
  type        = number
  default     = 3
}

variable "sqs_receive_wait_time" {
  description = "Long polling wait time for SQS queues in seconds"
  type        = number
  default     = 20
}

variable "eventbridge_schedule_rate" {
  description = "Schedule rate for EventBridge rules"
  type        = string
  default     = "rate(1 minute)"
}

variable "document_bucket_name" {
  description = "Name of the S3 bucket for documents"
  type        = string
  default     = "certiflow-local-documents"
}

variable "audit_bucket_name" {
  description = "Name of the S3 bucket for audit logs"
  type        = string
  default     = "certiflow-local-audit"
}

variable "dynamodb_table_name" {
  description = "Name of the main DynamoDB table"
  type        = string
  default     = "certiflow-main"
}

variable "dynamodb_idempotency_table_name" {
  description = "Name of the DynamoDB idempotency table"
  type        = string
  default     = "certiflow-idempotency"
}

variable "event_bus_name" {
  description = "Name of the EventBridge event bus"
  type        = string
  default     = "certiflow-events"
}

variable "sns_topic_name" {
  description = "Name of the SNS topic for alerts"
  type        = string
  default     = "certiflow-alerts"
}

variable "ses_domain" {
  description = "SES domain identity"
  type        = string
  default     = "certiflow.local"
}

variable "ses_email" {
  description = "SES email identity"
  type        = string
  default     = "noreply@certiflow.local"
}

variable "jwt_secret_name" {
  description = "Name of the JWT secret in Secrets Manager"
  type        = string
  default     = "certiflow/local/jwt-secret"
}

variable "db_config_secret_name" {
  description = "Name of the DB config secret in Secrets Manager"
  type        = string
  default     = "certiflow/local/db-config"
}

variable "state_machine_name" {
  description = "Name of the Step Functions state machine"
  type        = string
  default     = "certiflow-document-workflow"
}
