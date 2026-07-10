output "document_bucket_id" {
  value = aws_s3_bucket.documents.id
}

output "document_bucket_name" {
  value = aws_s3_bucket.documents.bucket
}

output "document_bucket_arn" {
  value = aws_s3_bucket.documents.arn
}

output "audit_bucket_id" {
  value = aws_s3_bucket.audit.id
}

output "audit_bucket_name" {
  value = aws_s3_bucket.audit.bucket
}

output "audit_bucket_arn" {
  value = aws_s3_bucket.audit.arn
}
