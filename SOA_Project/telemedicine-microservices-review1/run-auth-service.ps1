$ErrorActionPreference = 'Stop'
$envFile = Join-Path $PSScriptRoot '.env'
if (-not (Test-Path -LiteralPath $envFile)) { throw 'Create .env from .env.example and set JWT_SECRET.' }
foreach ($line in Get-Content -LiteralPath $envFile) {
    if ($line -match '^\s*([^#=\s]+)=(.*)$') {
        $name = $matches[1]; $value = $matches[2].Trim()
        if ($value.Length -ge 2 -and (($value.StartsWith('"') -and $value.EndsWith('"')) -or ($value.StartsWith("'") -and $value.EndsWith("'")))) { $value = $value.Substring(1, $value.Length - 2) }
        [Environment]::SetEnvironmentVariable($name, $value, 'Process')
    }
}
if ([string]::IsNullOrWhiteSpace($env:JWT_SECRET)) { throw 'Set JWT_SECRET in .env.' }
mvn -f (Join-Path $PSScriptRoot 'auth-service/pom.xml') spring-boot:run
exit $LASTEXITCODE
