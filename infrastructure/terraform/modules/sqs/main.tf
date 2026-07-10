variable "env" {
  description = "Environment name"
  type        = string
}

locals {
  prefix = "certiflow-${var.env}"
}

resource "aws_sqs_queue" "document_processing_dlq" {
  name                      = "${local.prefix}-document-processing-dlq"
  message_retention_seconds = 1209600
  receive_wait_time_seconds = 20
}

resource "aws_sqs_queue" "document_processing" {
  name                       = "${local.prefix}-document-processing-queue"
  visibility_timeout_seconds = 120
  message_retention_seconds  = 86400
  receive_wait_time_seconds  = 20
  redrive_policy = jsonencode({
    deadLetterTargetArn = aws_sqs_queue.document_processing_dlq.arn
    maxReceiveCount     = 3
  })
}

resource "aws_sqs_queue" "notification_dlq" {
  name                      = "${local.prefix}-notification-dlq"
  message_retention_seconds = 1209600
  receive_wait_time_seconds = 20
}

resource "aws_sqs_queue" "notification" {
  name                       = "${local.prefix}-notification-queue"
  visibility_timeout_seconds = 120
  message_retention_seconds  = 86400
  receive_wait_time_seconds  = 20
  redrive_policy = jsonencode({
    deadLetterTargetArn = aws_sqs_queue.notification_dlq.arn
    maxReceiveCount     = 3
  })
}

resource "aws_sqs_queue" "audit_dlq" {
  name                      = "${local.prefix}-audit-dlq"
  message_retention_seconds = 1209600
  receive_wait_time_seconds = 20
}

resource "aws_sqs_queue" "audit" {
  name                       = "${local.prefix}-audit-queue"
  visibility_timeout_seconds = 120
  message_retention_seconds  = 86400
  receive_wait_time_seconds  = 20
  redrive_policy = jsonencode({
    deadLetterTargetArn = aws_sqs_queue.audit_dlq.arn
    maxReceiveCount     = 3
  })
}

resource "aws_sqs_queue" "compliance_dlq" {
  name                      = "${local.prefix}-compliance-dlq"
  message_retention_seconds = 1209600
  receive_wait_time_seconds = 20
}

resource "aws_sqs_queue" "compliance" {
  name                       = "${local.prefix}-compliance-queue"
  visibility_timeout_seconds = 120
  message_retention_seconds  = 86400
  receive_wait_time_seconds  = 20
  redrive_policy = jsonencode({
    deadLetterTargetArn = aws_sqs_queue.compliance_dlq.arn
    maxReceiveCount     = 3
  })
}
