variable "env" {
  description = "Environment name"
  type        = string
}

variable "document_processing_lambda_arn" {
  description = "ARN of the document processing Lambda function"
  type        = string
  default     = null
}

variable "compliance_lambda_arn" {
  description = "ARN of the compliance Lambda function"
  type        = string
  default     = null
}

variable "step_functions_role_arn" {
  description = "ARN of the Step Functions IAM role"
  type        = string
  default     = null
}

locals {
  prefix = "certiflow-${var.env}"

  workflow_template = file("${path.module}/../../state-machines/document-workflow.json")

  doc_processing_arn = var.document_processing_lambda_arn != null ? var.document_processing_lambda_arn : "arn:aws:lambda:us-east-1:000000000000:function:${local.prefix}-document-processing"
  compliance_arn     = var.compliance_lambda_arn != null ? var.compliance_lambda_arn : "arn:aws:lambda:us-east-1:000000000000:function:${local.prefix}-compliance"

  workflow_definition = replace(
    replace(local.workflow_template, "$${document_processing_lambda_arn}", local.doc_processing_arn),
    "$${compliance_lambda_arn}",
    local.compliance_arn
  )
}

resource "aws_cloudwatch_log_group" "state_machine" {
  name              = "/aws/step-functions/${local.prefix}-document-workflow"
  retention_in_days = 30
}

resource "aws_sfn_state_machine" "document_workflow" {
  name     = "${local.prefix}-document-workflow"
  role_arn = var.step_functions_role_arn != null ? var.step_functions_role_arn : "arn:aws:iam::000000000000:role/${local.prefix}-step-functions-role"

  definition = local.workflow_definition

  type = "STANDARD"

  logging_configuration {
    log_destination        = "${aws_cloudwatch_log_group.state_machine.arn}:*"
    include_execution_data = true
    level                  = "ALL"
  }

  tracing_configuration {
    enabled = var.env == "aws" ? true : false
  }

  tags = {
    Name        = "${local.prefix}-document-workflow"
    Environment = var.env
  }
}
