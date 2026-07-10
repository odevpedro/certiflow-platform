output "main_table_name" {
  value = aws_dynamodb_table.main.name
}

output "main_table_arn" {
  value = aws_dynamodb_table.main.arn
}

output "main_table_id" {
  value = aws_dynamodb_table.main.id
}

output "idempotency_table_name" {
  value = aws_dynamodb_table.idempotency.name
}

output "idempotency_table_arn" {
  value = aws_dynamodb_table.idempotency.arn
}

output "idempotency_table_id" {
  value = aws_dynamodb_table.idempotency.id
}
