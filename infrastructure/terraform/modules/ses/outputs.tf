output "domain_identity_arn" {
  value = aws_ses_domain_identity.main.arn
}

output "domain_identity_id" {
  value = aws_ses_domain_identity.main.id
}

output "domain_identity_verification_token" {
  value = aws_ses_domain_identity.main.verification_token
}

output "email_identity_arn" {
  value = aws_ses_email_identity.noreply.arn
}

output "email_identity_email" {
  value = aws_ses_email_identity.noreply.email
}

output "dkim_tokens" {
  value = aws_ses_domain_dkim.main.dkim_tokens
}

output "mail_from_domain" {
  value = aws_ses_domain_mail_from.main.mail_from_domain
}
