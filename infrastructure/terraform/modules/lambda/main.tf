variable "env" {
  description = "Environment name"
  type        = string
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

variable "lambda_execution_role_arn" {
  description = "ARN of the Lambda execution IAM role"
  type        = string
  default     = null
}

variable "document_processing_queue_arn" {
  description = "ARN of the document processing queue"
  type        = string
  default     = null
}

variable "notification_queue_arn" {
  description = "ARN of the notification queue"
  type        = string
  default     = null
}

variable "audit_queue_arn" {
  description = "ARN of the audit queue"
  type        = string
  default     = null
}

variable "compliance_queue_arn" {
  description = "ARN of the compliance queue"
  type        = string
  default     = null
}

variable "document_bucket_name" {
  description = "Name of the documents S3 bucket"
  type        = string
  default     = null
}

variable "audit_bucket_name" {
  description = "Name of the audit S3 bucket"
  type        = string
  default     = null
}

variable "dynamodb_table_name" {
  description = "Name of the main DynamoDB table"
  type        = string
  default     = null
}

variable "idempotency_table_name" {
  description = "Name of the idempotency DynamoDB table"
  type        = string
  default     = null
}

variable "event_bus_name" {
  description = "Name of the EventBridge event bus"
  type        = string
  default     = null
}

variable "jwt_secret_name" {
  description = "Name of the JWT secret in Secrets Manager"
  type        = string
  default     = null
}

variable "expiration_scan_rule_arn" {
  description = "ARN of the expiration scan EventBridge rule"
  type        = string
  default     = null
}

locals {
  prefix = "certiflow-${var.env}"

  source_dir = "${path.module}/../../../../build/libs"

  common_environment = {
    ENV                   = var.env
    DOCUMENTS_BUCKET      = var.document_bucket_name
    AUDIT_BUCKET          = var.audit_bucket_name
    MAIN_TABLE            = var.dynamodb_table_name
    IDEMPOTENCY_TABLE     = var.idempotency_table_name
    EVENT_BUS_NAME        = var.event_bus_name
    JWT_SECRET_NAME       = var.jwt_secret_name
    DOCUMENT_QUEUE        = var.document_processing_queue_arn
    NOTIFICATION_QUEUE    = var.notification_queue_arn
    AUDIT_QUEUE           = var.audit_queue_arn
    COMPLIANCE_QUEUE      = var.compliance_queue_arn
    JAVA_TOOL_OPTIONS     = "-XX:+TieredCompilation -XX:TieredStopAtLevel=1"
  }
}

resource "aws_lambda_function" "document_processing" {
  function_name = "${local.prefix}-document-processing"
  role          = var.lambda_execution_role_arn
  runtime       = var.lambda_runtime
  handler       = "com.certiflow.handler.DocumentProcessingHandler"
  memory_size   = var.lambda_memory_size
  timeout       = var.lambda_timeout
  architectures = var.lambda_architectures

  filename         = "${local.source_dir}/certiflow-document-processing.zip"
  source_code_hash = fileexists("${local.source_dir}/certiflow-document-processing.zip") ? filebase64sha256("${local.source_dir}/certiflow-document-processing.zip") : null

  environment {
    variables = merge(local.common_environment, {
      HANDLER_STEP = "all"
    })
  }
}

resource "aws_lambda_function" "compliance" {
  function_name = "${local.prefix}-compliance"
  role          = var.lambda_execution_role_arn
  runtime       = var.lambda_runtime
  handler       = "com.certiflow.handler.ComplianceHandler"
  memory_size   = var.lambda_memory_size
  timeout       = var.lambda_timeout
  architectures = var.lambda_architectures

  filename         = "${local.source_dir}/certiflow-compliance.zip"
  source_code_hash = fileexists("${local.source_dir}/certiflow-compliance.zip") ? filebase64sha256("${local.source_dir}/certiflow-compliance.zip") : null

  environment {
    variables = local.common_environment
  }
}

resource "aws_lambda_function" "expiration_scan" {
  function_name = "${local.prefix}-expiration-scan"
  role          = var.lambda_execution_role_arn
  runtime       = var.lambda_runtime
  handler       = "com.certiflow.handler.ExpirationScanHandler"
  memory_size   = var.lambda_memory_size
  timeout       = var.lambda_timeout
  architectures = var.lambda_architectures

  filename         = "${local.source_dir}/certiflow-expiration-scan.zip"
  source_code_hash = fileexists("${local.source_dir}/certiflow-expiration-scan.zip") ? filebase64sha256("${local.source_dir}/certiflow-expiration-scan.zip") : null

  environment {
    variables = local.common_environment
  }
}

resource "aws_lambda_function" "notification" {
  function_name = "${local.prefix}-notification"
  role          = var.lambda_execution_role_arn
  runtime       = var.lambda_runtime
  handler       = "com.certiflow.handler.NotificationHandler"
  memory_size   = var.lambda_memory_size
  timeout       = var.lambda_timeout
  architectures = var.lambda_architectures

  filename         = "${local.source_dir}/certiflow-notification.zip"
  source_code_hash = fileexists("${local.source_dir}/certiflow-notification.zip") ? filebase64sha256("${local.source_dir}/certiflow-notification.zip") : null

  environment {
    variables = local.common_environment
  }
}

resource "aws_lambda_function" "audit" {
  function_name = "${local.prefix}-audit"
  role          = var.lambda_execution_role_arn
  runtime       = var.lambda_runtime
  handler       = "com.certiflow.handler.AuditHandler"
  memory_size   = var.lambda_memory_size
  timeout       = var.lambda_timeout
  architectures = var.lambda_architectures

  filename         = "${local.source_dir}/certiflow-audit.zip"
  source_code_hash = fileexists("${local.source_dir}/certiflow-audit.zip") ? filebase64sha256("${local.source_dir}/certiflow-audit.zip") : null

  environment {
    variables = local.common_environment
  }
}

resource "aws_lambda_function" "event_publisher" {
  function_name = "${local.prefix}-event-publisher"
  role          = var.lambda_execution_role_arn
  runtime       = var.lambda_runtime
  handler       = "com.certiflow.handler.EventPublisherHandler"
  memory_size   = var.lambda_memory_size
  timeout       = var.lambda_timeout
  architectures = var.lambda_architectures

  filename         = "${local.source_dir}/certiflow-event-publisher.zip"
  source_code_hash = fileexists("${local.source_dir}/certiflow-event-publisher.zip") ? filebase64sha256("${local.source_dir}/certiflow-event-publisher.zip") : null

  environment {
    variables = local.common_environment
  }
}

resource "aws_lambda_event_source_mapping" "document_processing" {
  count         = var.document_processing_queue_arn != null ? 1 : 0
  event_source_arn = var.document_processing_queue_arn
  function_name    = aws_lambda_function.document_processing.arn

  batch_size                         = 10
  maximum_batching_window_in_seconds = 5
  enabled                            = true
}

resource "aws_lambda_event_source_mapping" "notification" {
  count         = var.notification_queue_arn != null ? 1 : 0
  event_source_arn = var.notification_queue_arn
  function_name    = aws_lambda_function.notification.arn

  batch_size                         = 10
  maximum_batching_window_in_seconds = 5
  enabled                            = true
}

resource "aws_lambda_event_source_mapping" "audit" {
  count         = var.audit_queue_arn != null ? 1 : 0
  event_source_arn = var.audit_queue_arn
  function_name    = aws_lambda_function.audit.arn

  batch_size                         = 10
  maximum_batching_window_in_seconds = 5
  enabled                            = true
}

resource "aws_lambda_event_source_mapping" "compliance" {
  count         = var.compliance_queue_arn != null ? 1 : 0
  event_source_arn = var.compliance_queue_arn
  function_name    = aws_lambda_function.compliance.arn

  batch_size                         = 10
  maximum_batching_window_in_seconds = 5
  enabled                            = true
}

resource "aws_lambda_permission" "expiration_scan_eventbridge" {
  count         = var.expiration_scan_rule_arn != null ? 1 : 0
  statement_id  = "AllowEventBridgeInvokeExpirationScan"
  action        = "lambda:InvokeFunction"
  function_name = aws_lambda_function.expiration_scan.function_name
  principal     = "events.amazonaws.com"
  source_arn    = var.expiration_scan_rule_arn
}
