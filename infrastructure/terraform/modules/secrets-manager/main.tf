variable "env" {
  description = "Environment name"
  type        = string
}

locals {
  jwt_secret_name   = "certiflow/${var.env}/jwt-secret"
  db_config_name    = "certiflow/${var.env}/db-config"
}

resource "aws_secretsmanager_secret" "jwt_secret" {
  name                    = local.jwt_secret_name
  description             = "JWT signing secret for CertiFlow"
  recovery_window_in_days = 0
}

resource "aws_secretsmanager_secret_version" "jwt_secret" {
  secret_id = aws_secretsmanager_secret.jwt_secret.id
  secret_string = jsonencode({
    private-key = "MIHVAoEBAK8BAQEFAASCAmMwggJfAgEAAoGBAK8="
    algorithm   = "RS256"
    issuer      = "certiflow"
    expires-in  = 3600
  })
}

resource "aws_secretsmanager_secret" "db_config" {
  name                    = local.db_config_name
  description             = "Database connection configuration for CertiFlow"
  recovery_window_in_days = 0
}

resource "aws_secretsmanager_secret_version" "db_config" {
  secret_id = aws_secretsmanager_secret.db_config.id
  secret_string = jsonencode({
    host     = "localhost"
    port     = 5432
    database = "certiflow"
    username = "certiflow_user"
    password = "CHANGE_ME_IN_PRODUCTION"
  })
}
