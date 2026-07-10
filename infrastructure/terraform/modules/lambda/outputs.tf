output "document_processing_function_name" {
  value = aws_lambda_function.document_processing.function_name
}

output "document_processing_function_arn" {
  value = aws_lambda_function.document_processing.arn
}

output "document_processing_function_invoke_arn" {
  value = aws_lambda_function.document_processing.invoke_arn
}

output "compliance_function_name" {
  value = aws_lambda_function.compliance.function_name
}

output "compliance_function_arn" {
  value = aws_lambda_function.compliance.arn
}

output "compliance_function_invoke_arn" {
  value = aws_lambda_function.compliance.invoke_arn
}

output "expiration_scan_function_name" {
  value = aws_lambda_function.expiration_scan.function_name
}

output "expiration_scan_function_arn" {
  value = aws_lambda_function.expiration_scan.arn
}

output "expiration_scan_function_invoke_arn" {
  value = aws_lambda_function.expiration_scan.invoke_arn
}

output "notification_function_name" {
  value = aws_lambda_function.notification.function_name
}

output "notification_function_arn" {
  value = aws_lambda_function.notification.arn
}

output "notification_function_invoke_arn" {
  value = aws_lambda_function.notification.invoke_arn
}

output "audit_function_name" {
  value = aws_lambda_function.audit.function_name
}

output "audit_function_arn" {
  value = aws_lambda_function.audit.arn
}

output "audit_function_invoke_arn" {
  value = aws_lambda_function.audit.invoke_arn
}

output "event_publisher_function_name" {
  value = aws_lambda_function.event_publisher.function_name
}

output "event_publisher_function_arn" {
  value = aws_lambda_function.event_publisher.arn
}

output "event_publisher_function_invoke_arn" {
  value = aws_lambda_function.event_publisher.invoke_arn
}
