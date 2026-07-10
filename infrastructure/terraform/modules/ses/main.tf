variable "env" {
  description = "Environment name"
  type        = string
}

locals {
  domain = "certiflow.${var.env == "aws" ? "com" : "local"}"
  email  = "noreply@${local.domain}"
}

resource "aws_ses_domain_identity" "main" {
  domain = local.domain
}

resource "aws_ses_email_identity" "noreply" {
  email = local.email
}

resource "aws_ses_domain_dkim" "main" {
  domain = aws_ses_domain_identity.main.domain
}

resource "aws_ses_domain_mail_from" "main" {
  domain            = aws_ses_domain_identity.main.domain
  mail_from_domain  = "bounce.${local.domain}"
}
