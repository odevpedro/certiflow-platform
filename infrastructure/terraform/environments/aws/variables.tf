variable "aws_region" {
  description = "AWS region"
  type        = string
  default     = "us-east-1"
}

variable "env" {
  description = "Environment name"
  type        = string
  default     = "aws"
}

variable "lambda_memory_size" {
  description = "Memory size for Lambda functions in MB"
  type        = number
  default     = 256
}

variable "lambda_timeout" {
  description = "Timeout for Lambda functions in seconds"
  type        = number
  default     = 60
}

variable "lambda_runtime" {
  description = "Lambda runtime"
  type        = string
  default     = "java21"
}

variable "lambda_architectures" {
  description = "Lambda architectures"
  type        = list(string)
  default     = ["arm64"]
}

variable "sqs_visibility_timeout" {
  description = "Visibility timeout for SQS queues in seconds"
  type        = number
  default     = 120
}

variable "sqs_message_retention" {
  description = "Message retention period for SQS queues in seconds"
  type        = number
  default     = 86400
}

variable "sqs_max_receive_count" {
  description = "Maximum receive count before sending to DLQ"
  type        = number
  default     = 3
}

variable "sqs_receive_wait_time" {
  description = "Long polling wait time for SQS queues in seconds"
  type        = number
  default     = 20
}

variable "ses_domain" {
  description = "SES domain identity"
  type        = string
  default     = "certiflow.com"
}

variable "ses_email" {
  description = "SES email identity"
  type        = string
  default     = "noreply@certiflow.com"
}

variable "jwt_secret_name" {
  description = "Name of the JWT secret in Secrets Manager"
  type        = string
  default     = "certiflow/aws/jwt-secret"
}

variable "db_config_secret_name" {
  description = "Name of the DB config secret in Secrets Manager"
  type        = string
  default     = "certiflow/aws/db-config"
}

variable "state_machine_name" {
  description = "Name of the Step Functions state machine"
  type        = string
  default     = "certiflow-document-workflow"
}

variable "allow_real_aws_deployment" {
  description = "Safety flag that must be explicitly set to true for real AWS deployments"
  type        = bool
  default     = false
}

variable "kms_key_id" {
  description = "KMS key ID for encryption"
  type        = string
  default     = null
}
