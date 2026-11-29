output "instance_id" {
  value       = aws_instance.telemedicine.id
  description = "EC2 instance ID; manage it with Systems Manager Session Manager."
}

output "public_ip" {
  value       = aws_instance.telemedicine.public_ip
  description = "Public IPv4 address; inbound HTTP is restricted by the configured /32 source CIDR."
}

output "frontend_url" {
  value       = "http://${aws_instance.telemedicine.public_ip}/"
  description = "Temporary HTTP demo URL. Do not use with real patient data; HTTPS needs a domain and certificate."
}

output "swagger_url" {
  value       = "http://${aws_instance.telemedicine.public_ip}/swagger-ui/index.html"
  description = "Gateway Swagger UI proxied through the frontend container."
}

output "application_env_parameter_name" {
  value       = var.application_env_parameter_name
  description = "Create this SSM SecureString before applying Terraform; its value is not managed by Terraform."
}

output "deployment_bucket" {
  value       = aws_s3_bucket.deployment.bucket
  description = "Private, encrypted bucket used for the source bundle."
}
