output "document_processing_queue_id" {
  value = aws_sqs_queue.document_processing.id
}

output "document_processing_queue_url" {
  value = aws_sqs_queue.document_processing.url
}

output "document_processing_queue_arn" {
  value = aws_sqs_queue.document_processing.arn
}

output "document_processing_dlq_id" {
  value = aws_sqs_queue.document_processing_dlq.id
}

output "document_processing_dlq_url" {
  value = aws_sqs_queue.document_processing_dlq.url
}

output "document_processing_dlq_arn" {
  value = aws_sqs_queue.document_processing_dlq.arn
}

output "notification_queue_id" {
  value = aws_sqs_queue.notification.id
}

output "notification_queue_url" {
  value = aws_sqs_queue.notification.url
}

output "notification_queue_arn" {
  value = aws_sqs_queue.notification.arn
}

output "notification_dlq_id" {
  value = aws_sqs_queue.notification_dlq.id
}

output "notification_dlq_url" {
  value = aws_sqs_queue.notification_dlq.url
}

output "notification_dlq_arn" {
  value = aws_sqs_queue.notification_dlq.arn
}

output "audit_queue_id" {
  value = aws_sqs_queue.audit.id
}

output "audit_queue_url" {
  value = aws_sqs_queue.audit.url
}

output "audit_queue_arn" {
  value = aws_sqs_queue.audit.arn
}

output "audit_dlq_id" {
  value = aws_sqs_queue.audit_dlq.id
}

output "audit_dlq_url" {
  value = aws_sqs_queue.audit_dlq.url
}

output "audit_dlq_arn" {
  value = aws_sqs_queue.audit_dlq.arn
}

output "compliance_queue_id" {
  value = aws_sqs_queue.compliance.id
}

output "compliance_queue_url" {
  value = aws_sqs_queue.compliance.url
}

output "compliance_queue_arn" {
  value = aws_sqs_queue.compliance.arn
}

output "compliance_dlq_id" {
  value = aws_sqs_queue.compliance_dlq.id
}

output "compliance_dlq_url" {
  value = aws_sqs_queue.compliance_dlq.url
}

output "compliance_dlq_arn" {
  value = aws_sqs_queue.compliance_dlq.arn
}
