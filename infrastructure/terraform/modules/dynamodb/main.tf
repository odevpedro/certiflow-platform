variable "env" {
  description = "Environment name"
  type        = string
}

locals {
  table_name            = "certiflow-${var.env}"
  idempotency_table_name = "certiflow-${var.env}-idempotency"
}

resource "aws_dynamodb_table" "main" {
  name         = local.table_name
  billing_mode = "PAY_PER_REQUEST"
  hash_key     = "PK"
  range_key    = "SK"

  attribute {
    name = "PK"
    type = "S"
  }

  attribute {
    name = "SK"
    type = "S"
  }

  attribute {
    name = "tenantId"
    type = "S"
  }

  attribute {
    name = "status"
    type = "S"
  }

  attribute {
    name = "documentId"
    type = "S"
  }

  attribute {
    name = "expiresAt"
    type = "S"
  }

  attribute {
    name = "email"
    type = "S"
  }

  attribute {
    name = "assignedTo"
    type = "S"
  }

  attribute {
    name = "supplierId"
    type = "S"
  }

  attribute {
    name = "occurredAt"
    type = "S"
  }

  attribute {
    name = "nextAttemptAt"
    type = "S"
  }

  attribute {
    name = "scheduledAt"
    type = "S"
  }

  global_secondary_index {
    name            = "tenant-status-index"
    hash_key        = "tenantId"
    range_key       = "status"
    projection_type = "ALL"
  }

  global_secondary_index {
    name            = "expiration-index"
    hash_key        = "documentId"
    range_key       = "expiresAt"
    projection_type = "ALL"
  }

  global_secondary_index {
    name            = "email-index"
    hash_key        = "email"
    range_key       = "tenantId"
    projection_type = "ALL"
  }

  global_secondary_index {
    name            = "tenant-assignee-index"
    hash_key        = "tenantId"
    range_key       = "assignedTo"
    projection_type = "ALL"
  }

  global_secondary_index {
    name            = "supplier-document-index"
    hash_key        = "supplierId"
    range_key       = "documentId"
    projection_type = "ALL"
  }

  global_secondary_index {
    name            = "audit-date-index"
    hash_key        = "tenantId"
    range_key       = "occurredAt"
    projection_type = "ALL"
  }

  global_secondary_index {
    name            = "outbox-status-index"
    hash_key        = "status"
    range_key       = "nextAttemptAt"
    projection_type = "ALL"
  }

  global_secondary_index {
    name            = "notification-pending-index"
    hash_key        = "status"
    range_key       = "scheduledAt"
    projection_type = "ALL"
  }

  point_in_time_recovery {
    enabled = var.env == "aws" ? true : false
  }

  tags = {
    Name        = local.table_name
    Environment = var.env
  }
}

resource "aws_dynamodb_table" "idempotency" {
  name         = local.idempotency_table_name
  billing_mode = "PAY_PER_REQUEST"
  hash_key     = "idempotencyKey"

  attribute {
    name = "idempotencyKey"
    type = "S"
  }

  ttl {
    attribute_name = "expiresAt"
    enabled        = true
  }

  point_in_time_recovery {
    enabled = var.env == "aws" ? true : false
  }

  tags = {
    Name        = local.idempotency_table_name
    Environment = var.env
  }
}
