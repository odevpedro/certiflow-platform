variable "env" {
  description = "Environment name"
  type        = string
}

variable "notification_queue_arn" {
  description = "ARN of the notification SQS queue"
  type        = string
  default     = null
}

locals {
  topic_name = "certiflow-${var.env}"
}

resource "aws_sns_topic" "alerts" {
  name = local.topic_name
}

resource "aws_sns_topic_subscription" "notification_queue" {
  count     = var.notification_queue_arn != null ? 1 : 0
  topic_arn = aws_sns_topic.alerts.arn
  protocol  = "sqs"
  endpoint  = var.notification_queue_arn
}
