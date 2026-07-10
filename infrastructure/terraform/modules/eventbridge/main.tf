variable "env" {
  description = "Environment name"
  type        = string
}

variable "document_processing_queue_arn" {
  description = "ARN of the document processing queue"
  type        = string
  default     = null
}

variable "document_processing_queue_url" {
  description = "URL of the document processing queue"
  type        = string
  default     = null
}

variable "notification_queue_arn" {
  description = "ARN of the notification queue"
  type        = string
  default     = null
}

variable "notification_queue_url" {
  description = "URL of the notification queue"
  type        = string
  default     = null
}

variable "audit_queue_arn" {
  description = "ARN of the audit queue"
  type        = string
  default     = null
}

variable "audit_queue_url" {
  description = "URL of the audit queue"
  type        = string
  default     = null
}

variable "compliance_queue_arn" {
  description = "ARN of the compliance queue"
  type        = string
  default     = null
}

variable "compliance_queue_url" {
  description = "URL of the compliance queue"
  type        = string
  default     = null
}

locals {
  bus_name = "certiflow-${var.env}"
}

resource "aws_cloudwatch_event_bus" "main" {
  name = local.bus_name
}

resource "aws_cloudwatch_event_rule" "document_uploaded" {
  name           = "${local.bus_name}-document-uploaded-rule"
  event_bus_name = aws_cloudwatch_event_bus.main.name

  event_pattern = jsonencode({
    source      = ["aws.s3"]
    detail-type = ["Object Created"]
  })
}

resource "aws_cloudwatch_event_target" "document_uploaded" {
  count          = var.document_processing_queue_arn != null ? 1 : 0
  rule           = aws_cloudwatch_event_rule.document_uploaded.name
  event_bus_name = aws_cloudwatch_event_bus.main.name
  arn            = var.document_processing_queue_arn
}

resource "aws_cloudwatch_event_rule" "expiration_scan" {
  name           = "${local.bus_name}-expiration-scan-rule"
  event_bus_name = aws_cloudwatch_event_bus.main.name

  schedule_expression = var.env == "aws" ? "cron(0 * * * ? *)" : "rate(1 minute)"
}

resource "aws_sqs_queue_policy" "document_processing" {
  count     = var.document_processing_queue_url != null ? 1 : 0
  queue_url = var.document_processing_queue_url

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect = "Allow"
        Principal = {
          Service = "events.amazonaws.com"
        }
        Action   = "sqs:SendMessage"
        Resource = var.document_processing_queue_arn
        Condition = {
          ArnEquals = {
            "aws:SourceArn" = aws_cloudwatch_event_rule.document_uploaded.arn
          }
        }
      }
    ]
  })
}
