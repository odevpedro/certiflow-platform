variable "env" {
  description = "Environment name"
  type        = string
}

locals {
  prefix = "certiflow-${var.env}"

  function_names = [
    "document-processing",
    "compliance",
    "expiration-scan",
    "notification",
    "audit",
    "event-publisher",
  ]
}

resource "aws_cloudwatch_log_group" "lambda" {
  for_each = toset(local.function_names)

  name              = "/aws/lambda/${local.prefix}-${each.key}"
  retention_in_days = var.env == "aws" ? 30 : 7

  tags = {
    Name        = "${local.prefix}-${each.key}"
    Environment = var.env
  }
}

resource "aws_cloudwatch_log_group" "api_gateway" {
  name              = "/aws/api-gateway/${local.prefix}"
  retention_in_days = var.env == "aws" ? 30 : 7

  tags = {
    Name        = "${local.prefix}-api-gateway"
    Environment = var.env
  }
}

resource "aws_cloudwatch_log_group" "step_functions" {
  name              = "/aws/step-functions/${local.prefix}-document-workflow"
  retention_in_days = var.env == "aws" ? 30 : 7

  tags = {
    Name        = "${local.prefix}-document-workflow"
    Environment = var.env
  }
}

resource "aws_cloudwatch_metric_alarm" "document_processing_dlq_depth" {
  alarm_name          = "${local.prefix}-document-processing-dlq-depth"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 1
  metric_name         = "ApproximateNumberOfMessagesVisible"
  namespace           = "AWS/SQS"
  period              = 300
  statistic           = "Sum"
  threshold           = 10
  alarm_description   = "Document processing DLQ has accumulated messages"
  alarm_actions       = []

  dimensions = {
    QueueName = "${local.prefix}-document-processing-dlq"
  }
}

resource "aws_cloudwatch_metric_alarm" "notification_dlq_depth" {
  alarm_name          = "${local.prefix}-notification-dlq-depth"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 1
  metric_name         = "ApproximateNumberOfMessagesVisible"
  namespace           = "AWS/SQS"
  period              = 300
  statistic           = "Sum"
  threshold           = 10
  alarm_description   = "Notification DLQ has accumulated messages"
  alarm_actions       = []

  dimensions = {
    QueueName = "${local.prefix}-notification-dlq"
  }
}

resource "aws_cloudwatch_metric_alarm" "lambda_error_rate" {
  alarm_name          = "${local.prefix}-lambda-error-rate"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 2
  metric_name         = "Errors"
  namespace           = "AWS/Lambda"
  period              = 300
  statistic           = "Sum"
  threshold           = 5
  alarm_description   = "Lambda function error rate is elevated"
  alarm_actions       = []

  dimensions = {
    FunctionName = "${local.prefix}-document-processing"
  }
}
