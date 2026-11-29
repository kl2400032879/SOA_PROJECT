# AWS demo deployment (Mumbai)

This deployment runs the full Docker Compose stack on one Ubuntu EC2 host. The frontend is the only public application entry point; it serves the SPA and proxies API, Swagger, and OpenAPI requests to the internal API Gateway. MySQL, Eureka, and the Spring services are not published publicly. The security group opens HTTP port 80 only for one explicitly configured IPv4 `/32`. This HTTP-only setup is for a restricted demo and must not carry real patient data; HTTPS needs a domain and certificate.

Terraform is prepared under `deployment/terraform/aws`. It creates an EC2 instance, encrypted gp3 root disk, private encrypted source-bundle S3 bucket, restricted security group, and a least-privilege instance role for SSM, the source bundle, and the named SSM SecureString. It does not create a managed database. The Compose MySQL database runs on the EC2 host. Application secrets stay out of Terraform state and source files, but the SecureString must be created separately before the host boots.

## Windows setup: AWS CLI IAM Identity Center (SSO)

1. Install the AWS CLI v2 for Windows using the official [AWS CLI installation guide](https://docs.aws.amazon.com/cli/latest/userguide/getting-started-install.html). Open a new PowerShell window and check `aws --version`.
2. Ask your AWS account administrator for the IAM Identity Center **Start URL**, **Identity Center home region**, and a permission set assigned to your user with the deployment permissions described below. SSO region is the Identity Center home region; it may differ from Mumbai (`ap-south-1`). Do not use or paste access keys.
3. Configure a named profile:

   ```powershell
   aws configure sso --profile telemedicine-deploy
   ```

   Enter the Start URL and Identity Center region when prompted, select the assigned account and role, set the CLI default client region to `ap-south-1`, and choose `json` output.

4. Sign in and confirm the account identity:

   ```powershell
   aws sso login --profile telemedicine-deploy
   aws sts get-caller-identity --profile telemedicine-deploy
   $env:AWS_PROFILE = 'telemedicine-deploy'
   $env:AWS_DEFAULT_REGION = 'ap-south-1'
   ```

   The identity output should be your intended AWS account and assigned role. Never share the SSO cache or credentials.

## Prepare and inspect (no infrastructure is launched)

From the project root in PowerShell:

```powershell
winget install Hashicorp.Terraform
terraform -version
Copy-Item deployment/terraform/aws/terraform.tfvars.example deployment/terraform/aws/terraform.tfvars
$myPublicIp = (Invoke-RestMethod https://checkip.amazonaws.com).Trim()
Write-Output "Set allowed_ingress_cidrs to $myPublicIp/32 in deployment/terraform/aws/terraform.tfvars"
```

Edit `terraform.tfvars` to set that IPv4 `/32`. Leave SSH ingress empty; administration is designed for Systems Manager Session Manager. `terraform init`, `terraform fmt -check`, `terraform validate`, and `terraform plan` prepare/inspect the deployment; `plan` does not create resources. Review the plan and a fresh cost estimate before any `apply`.

The instance size defaults to `t3.xlarge` because the stack has ten Spring Boot services plus MySQL and the frontend. If the cost is too high, reduce services or right-size only after measuring memory; a smaller host may fail to start the entire stack. Cost depends on runtime, storage, public IPv4, data transfer, taxes, and account discounts. Use the [AWS Pricing Calculator](https://calculator.aws/) with EC2 `ap-south-1` `t3.xlarge` for the intended monthly hours, 40 GB gp3, one public IPv4 address, S3 bundle storage/requests, and expected data transfer. No AWS `apply` has been run as part of this repository work.

## Secrets and eventual deployment

Create a local `application-env` file from `application-env.example` (same directory), replace every placeholder locally, and do not commit/share it. Use unique strong database, JWT, and internal API secrets, and a Gmail app password. Never place secret values in `terraform.tfvars`, Terraform variables, terminal command arguments, source control, or screenshots. Store it as an SSM Parameter Store `SecureString` named `/telemedicine-demo/application-env`; use an approved customer-managed KMS key if your organization requires one. Restrict `ssm:PutParameter` to the operator role. Review the cost estimate and obtain explicit approval before creating the parameter or running `terraform apply`.

After an approved apply, Terraform outputs the host IP and URLs. Browse to `http://<host-ip>/` for the frontend and `http://<host-ip>/swagger-ui/index.html` for Gateway Swagger. Only the configured `/32` can connect. SSH is closed; use Session Manager. To stop compute charges, stop/terminate the instance; note that storage and any retained resources can continue to incur charges. `terraform destroy` removes the Terraform-managed instance and deployment bucket, but does not delete the separately managed SSM parameter.

## Deployment role permissions

The SSO permission set needs narrowly scoped create/read/update/delete access for the Terraform-managed EC2, security-group, IAM role/profile/policy, S3 bucket/object, and related VPC discovery resources, plus `iam:PassRole` for this deployment's EC2 role. It also needs read access for pricing/cost estimation and `ssm:PutParameter` only for the deployment SecureString if you manage that parameter through the CLI. Have the account administrator tailor resource scoping to the account's guardrails. The EC2 runtime role is separately restricted to SSM management, reading this bundle, and reading/decrypting only the configured application parameter.
