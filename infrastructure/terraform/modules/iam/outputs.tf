output "lambda_execution_role_arn" {
  value = aws_iam_role.lambda_execution.arn
}

output "lambda_execution_role_name" {
  value = aws_iam_role.lambda_execution.name
}

output "api_gateway_role_arn" {
  value = aws_iam_role.api_gateway.arn
}

output "api_gateway_role_name" {
  value = aws_iam_role.api_gateway.name
}

output "step_functions_role_arn" {
  value = aws_iam_role.step_functions.arn
}

output "step_functions_role_name" {
  value = aws_iam_role.step_functions.name
}

output "eventbridge_role_arn" {
  value = aws_iam_role.eventbridge.arn
}

output "eventbridge_role_name" {
  value = aws_iam_role.eventbridge.name
}
