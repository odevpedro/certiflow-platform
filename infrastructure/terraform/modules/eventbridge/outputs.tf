output "bus_name" {
  value = aws_cloudwatch_event_bus.main.name
}

output "bus_arn" {
  value = aws_cloudwatch_event_bus.main.arn
}

output "document_uploaded_rule_name" {
  value = aws_cloudwatch_event_rule.document_uploaded.name
}

output "document_uploaded_rule_arn" {
  value = aws_cloudwatch_event_rule.document_uploaded.arn
}

output "expiration_scan_rule_name" {
  value = aws_cloudwatch_event_rule.expiration_scan.name
}

output "expiration_scan_rule_arn" {
  value = aws_cloudwatch_event_rule.expiration_scan.arn
}
