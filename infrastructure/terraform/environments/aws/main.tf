terraform {
  required_version = ">= 1.5"
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.0"
    }
  }
  backend "s3" {
    bucket         = "certiflow-terraform-state"
    key            = "aws/terraform.tfstate"
    region         = "us-east-1"
    encrypt        = true
    dynamodb_table = "certiflow-terraform-locks"
  }
}

provider "aws" {
  region = var.aws_region

  default_tags {
    tags = {
      Project     = "CertiFlow"
      Environment = "aws"
      ManagedBy   = "Terraform"
    }
  }
}

data "aws_caller_identity" "current" {}

data "aws_region" "current" {}

locals {
  aws_account_id    = data.aws_caller_identity.current.account_id
  aws_region        = data.aws_region.current.name
  deployment_allowed = var.allow_real_aws_deployment
}

check "real_aws_safety" {
  assert {
    condition     = local.deployment_allowed
    error_message = <<-EOT
      REAL AWS DEPLOYMENT BLOCKED.
      You must set allow_real_aws_deployment = true in your terraform.tfvars or
      pass -var="allow_real_aws_deployment=true" to confirm you intend to deploy
      to production AWS infrastructure.
    EOT
  }
}

module "s3" {
  source = "../../modules/s3"
  env    = "aws"
}

module "dynamodb" {
  source = "../../modules/dynamodb"
  env    = "aws"
}

module "sqs" {
  source = "../../modules/sqs"
  env    = "aws"
}

module "eventbridge" {
  source = "../../modules/eventbridge"
  env    = "aws"

  document_processing_queue_arn = module.sqs.document_processing_queue_arn
  document_processing_queue_url = module.sqs.document_processing_queue_url
}

module "sns" {
  source = "../../modules/sns"
  env    = "aws"

  notification_queue_arn = module.sqs.notification_queue_arn
}

module "ses" {
  source = "../../modules/ses"
  env    = "aws"
}

module "secrets-manager" {
  source = "../../modules/secrets-manager"
  env    = "aws"
}

module "iam" {
  source = "../../modules/iam"
  env    = "aws"
}

module "lambda" {
  source     = "../../modules/lambda"
  env        = "aws"

  lambda_execution_role_arn     = module.iam.lambda_execution_role_arn
  document_processing_queue_arn = module.sqs.document_processing_queue_arn
  notification_queue_arn        = module.sqs.notification_queue_arn
  audit_queue_arn               = module.sqs.audit_queue_arn
  compliance_queue_arn          = module.sqs.compliance_queue_arn
  document_bucket_name          = module.s3.document_bucket_name
  audit_bucket_name             = module.s3.audit_bucket_name
  dynamodb_table_name           = module.dynamodb.main_table_name
  idempotency_table_name        = module.dynamodb.idempotency_table_name
  event_bus_name                = module.eventbridge.bus_name
  jwt_secret_name               = module.secrets-manager.jwt_secret_name
  expiration_scan_rule_arn      = module.eventbridge.expiration_scan_rule_arn

  depends_on = [module.iam, module.s3, module.sqs, module.eventbridge, module.dynamodb, module.secrets-manager]
}

module "step-functions" {
  source     = "../../modules/step-functions"
  env        = "aws"

  document_processing_lambda_arn = module.lambda.document_processing_function_arn
  compliance_lambda_arn          = module.lambda.compliance_function_arn
  step_functions_role_arn        = module.iam.step_functions_role_arn

  depends_on = [module.lambda]
}

module "cloudwatch" {
  source = "../../modules/cloudwatch"
  env    = "aws"
}

output "account_id" {
  value = local.aws_account_id
}

output "region" {
  value = local.aws_region
}


output "document_bucket" {
  value = module.s3.document_bucket_name
}

output "audit_bucket" {
  value = module.s3.audit_bucket_name
}

output "main_table" {
  value = module.dynamodb.main_table_name
}

output "event_bus_name" {
  value = module.eventbridge.bus_name
}

output "document_processing_queue" {
  value = module.sqs.document_processing_queue_url
}

output "notification_queue" {
  value = module.sqs.notification_queue_url
}

output "audit_queue" {
  value = module.sqs.audit_queue_url
}

output "compliance_queue" {
  value = module.sqs.compliance_queue_url
}

output "state_machine_arn" {
  value = module.step-functions.state_machine_arn
}
