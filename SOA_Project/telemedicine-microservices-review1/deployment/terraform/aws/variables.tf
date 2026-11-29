variable "aws_region" {
  description = "AWS region for the application VM."
  type        = string
  default     = "ap-south-1"
}
variable "environment" {
  description = "Environment label used for resource names."
  type        = string
  default     = "telemedicine-demo"
}
variable "instance_type" {
  description = "EC2 size; select enough memory for all Spring services and MySQL."
  type        = string
  default     = "t3.xlarge"
}
variable "allowed_ingress_cidrs" {
  description = "Trusted public IPv4 CIDR allowed to access the HTTP demo frontend (use your address with /32). Empty disables inbound web access."
  type        = string
  default     = ""
  validation {
    condition     = var.allowed_ingress_cidrs == "" || (can(cidrhost(var.allowed_ingress_cidrs, 0)) && can(regex("^([0-9]{1,3}\\.){3}[0-9]{1,3}/32$", var.allowed_ingress_cidrs)))
    error_message = "Set one IPv4 address with a /32 mask, or leave empty to disable web ingress."
  }
}
variable "admin_ssh_cidr" {
  description = "Optional trusted IPv4 CIDR for SSH; leave empty and use Systems Manager instead."
  type        = string
  default     = ""
}
variable "root_volume_gb" {
  description = "Encrypted VM root disk size."
  type        = number
  default     = 40
}

variable "application_env_parameter_name" {
  description = "Name of a pre-created SSM Parameter Store SecureString containing the Compose .env values. The value is never stored in Terraform state."
  type        = string
  default     = "/telemedicine-demo/application-env"
  validation {
    condition     = startswith(var.application_env_parameter_name, "/")
    error_message = "Use an absolute Parameter Store name beginning with /."
  }
}
