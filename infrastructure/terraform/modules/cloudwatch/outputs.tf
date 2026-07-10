output "lambda_log_groups" {
  value = {
    for name, group in aws_cloudwatch_log_group.lambda : name => group.name
  }
}

output "api_gateway_log_group" {
  value = aws_cloudwatch_log_group.api_gateway.name
}

output "step_functions_log_group" {
  value = aws_cloudwatch_log_group.step_functions.name
}

output "log_group_names" {
  value = [for group in aws_cloudwatch_log_group.lambda : group.name]
}
