terraform {
  required_version = ">= 1.5"
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.0"
    }
  }
  backend "local" {}
}

provider "aws" {
  access_key                  = "test"
  secret_key                  = "test"
  region                      = "us-east-1"
  skip_credentials_validation = true
  skip_metadata_api_check     = true
  skip_requesting_account_id  = true
  skip_region_validation      = true
  skip_ec2_required_dedicated = false
  use_fips_endpoint           = false

  endpoints {
    dynamodb       = "http://localhost:4566"
    s3             = "http://localhost:4566"
    sqs            = "http://localhost:4566"
    events         = "http://localhost:4566"
    lambda         = "http://localhost:4566"
    sns            = "http://localhost:4566"
    ses            = "http://localhost:4566"
    secretsmanager = "http://localhost:4566"
    stepfunctions  = "http://localhost:4566"
    cognito        = "http://localhost:4566"
    cloudwatch     = "http://localhost:4566"
    iam            = "http://localhost:4566"
    kms            = "http://localhost:4566"
    sts            = "http://localhost:4566"
  }
}

module "s3" {
  source = "../../modules/s3"
  env    = "local"
}

module "dynamodb" {
  source = "../../modules/dynamodb"
  env    = "local"
}

module "sqs" {
  source = "../../modules/sqs"
  env    = "local"
}

module "eventbridge" {
  source = "../../modules/eventbridge"
  env    = "local"

  document_processing_queue_arn = module.sqs.document_processing_queue_arn
  document_processing_queue_url = module.sqs.document_processing_queue_url
}

module "sns" {
  source = "../../modules/sns"
  env    = "local"

  notification_queue_arn = module.sqs.notification_queue_arn
}

module "ses" {
  source = "../../modules/ses"
  env    = "local"
}

module "secrets-manager" {
  source = "../../modules/secrets-manager"
  env    = "local"
}

module "iam" {
  source = "../../modules/iam"
  env    = "local"
}

module "lambda" {
  source     = "../../modules/lambda"
  env        = "local"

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
  env        = "local"

  document_processing_lambda_arn = module.lambda.document_processing_function_arn
  compliance_lambda_arn          = module.lambda.compliance_function_arn

  depends_on = [module.lambda]
}

output "api_url" {
  value = "http://localhost:4566/restapis"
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
