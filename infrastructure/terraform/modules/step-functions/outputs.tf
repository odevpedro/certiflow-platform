output "state_machine_id" {
  value = aws_sfn_state_machine.document_workflow.id
}

output "state_machine_arn" {
  value = aws_sfn_state_machine.document_workflow.arn
}

output "state_machine_name" {
  value = aws_sfn_state_machine.document_workflow.name
}

output "state_machine_status" {
  value = aws_sfn_state_machine.document_workflow.status
}

output "state_machine_log_group" {
  value = aws_cloudwatch_log_group.state_machine.name
}
