data "aws_caller_identity" "current" {}
data "aws_partition" "current" {}
data "aws_ami" "ubuntu" {
  most_recent = true
  owners      = ["099720109477"] # Canonical
  filter {
    name   = "name"
    values = ["ubuntu/images/hvm-ssd-gp3/ubuntu-noble-24.04-amd64-server-*"]
  }
  filter {
    name   = "architecture"
    values = ["x86_64"]
  }
  filter {
    name   = "virtualization-type"
    values = ["hvm"]
  }
}
locals {
  project_root = abspath("${path.module}/../../..")
  env_parameter_arn = "arn:${data.aws_partition.current.partition}:ssm:${var.aws_region}:${data.aws_caller_identity.current.account_id}:parameter${var.application_env_parameter_name}"
}

# Package source without local credentials, build output, or dependency caches.
data "archive_file" "application" {
  type        = "zip"
  source_dir  = local.project_root
  output_path = "${path.module}/.terraform/telemedicine-source.zip"
  excludes = [
    ".env",
    ".env.*",
    ".git/**",
    ".terraform/**",
    "deployment/terraform/aws/application-env",
    "deployment/terraform/aws/application-env.*",
    "deployment/terraform/aws/*.tfvars",
    "deployment/terraform/aws/terraform.tfstate*",
    "deployment/terraform/aws/*.tfplan",
    "**/target/**",
    "frontend/node_modules/**",
    "frontend/dist/**",
    "**/.idea/**",
    "**/.vscode/**",
    "**/*.log",
  ]
}

resource "aws_s3_bucket" "deployment" {
  bucket_prefix = "telemedicine-${data.aws_caller_identity.current.account_id}-"
  force_destroy = true
  tags = { Name = "${var.environment}-deployment-bundle", Environment = var.environment }
}

resource "aws_s3_bucket_public_access_block" "deployment" {
  bucket                  = aws_s3_bucket.deployment.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_server_side_encryption_configuration" "deployment" {
  bucket = aws_s3_bucket.deployment.id
  rule {
    apply_server_side_encryption_by_default { sse_algorithm = "AES256" }
  }
}

resource "aws_s3_bucket_policy" "deployment_tls_only" {
  bucket = aws_s3_bucket.deployment.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Sid       = "DenyInsecureTransport"
      Effect    = "Deny"
      Principal = "*"
      Action    = "s3:*"
      Resource  = [aws_s3_bucket.deployment.arn, "${aws_s3_bucket.deployment.arn}/*"]
      Condition = { Bool = { "aws:SecureTransport" = "false" } }
    }]
  })
}

resource "aws_s3_object" "application" {
  bucket                 = aws_s3_bucket.deployment.id
  key                    = "telemedicine-source.zip"
  source                 = data.archive_file.application.output_path
  source_hash            = data.archive_file.application.output_base64sha256
  server_side_encryption = "AES256"
  depends_on             = [aws_s3_bucket_public_access_block.deployment, aws_s3_bucket_server_side_encryption_configuration.deployment, aws_s3_bucket_policy.deployment_tls_only]
}

resource "aws_security_group" "telemedicine" {
  name_prefix = "${var.environment}-"
  description = "Restrict the demo frontend to the explicitly configured trusted IPv4 address."
  dynamic "ingress" {
    for_each = var.allowed_ingress_cidrs == "" ? [] : [var.allowed_ingress_cidrs]
    content {
      description = "Carewell HTTP demo frontend"
      from_port   = 80
      to_port     = 80
      protocol    = "tcp"
      cidr_blocks = [ingress.value]
    }
  }
  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }
  tags = { Name = "${var.environment}-sg", Environment = var.environment }
}

resource "aws_iam_role" "instance" {
  name_prefix        = "${var.environment}-ssm-"
  assume_role_policy = jsonencode({ Version = "2012-10-17", Statement = [{ Effect = "Allow", Principal = { Service = "ec2.amazonaws.com" }, Action = "sts:AssumeRole" }] })
}

resource "aws_iam_role_policy_attachment" "ssm_core" {
  role       = aws_iam_role.instance.name
  policy_arn = "arn:${data.aws_partition.current.partition}:iam::aws:policy/AmazonSSMManagedInstanceCore"
}

resource "aws_iam_role_policy" "bootstrap" {
  name = "${var.environment}-bootstrap-read-only"
  role = aws_iam_role.instance.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      { Effect = "Allow", Action = ["s3:GetObject"], Resource = aws_s3_object.application.arn },
      { Effect = "Allow", Action = ["s3:GetBucketLocation"], Resource = aws_s3_bucket.deployment.arn },
      { Effect = "Allow", Action = ["ssm:GetParameter"], Resource = local.env_parameter_arn },
      {
        Effect   = "Allow"
        Action   = ["kms:Decrypt"]
        Resource = "*"
        Condition = {
          StringEquals = { "kms:EncryptionContext:PARAMETER_ARN" = local.env_parameter_arn }
        }
      },
    ]
  })
}

resource "aws_iam_instance_profile" "instance" {
  name_prefix = "${var.environment}-"
  role        = aws_iam_role.instance.name
}

resource "aws_instance" "telemedicine" {
  ami                         = data.aws_ami.ubuntu.id
  instance_type               = var.instance_type
  vpc_security_group_ids      = [aws_security_group.telemedicine.id]
  iam_instance_profile        = aws_iam_instance_profile.instance.name
  associate_public_ip_address = true
  user_data_replace_on_change = false
  user_data = templatefile("${path.module}/cloud-init.sh.tftpl", {
    aws_region       = var.aws_region
    bundle_bucket    = aws_s3_bucket.deployment.id
    bundle_key       = aws_s3_object.application.key
    env_parameter    = var.application_env_parameter_name
  })
  root_block_device {
    volume_size           = var.root_volume_gb
    volume_type           = "gp3"
    encrypted             = true
    delete_on_termination = true
  }
  metadata_options {
    http_tokens = "required"
  }
  tags = { Name = "${var.environment}-host", Environment = var.environment }
}
