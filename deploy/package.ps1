# ScriptWander one-click deploy package builder (Windows PowerShell)
# Builds frontend + backend and creates scriptwander-deploy.tar.gz for Ubuntu server install.
# Usage: powershell -ExecutionPolicy Bypass -File deploy\package.ps1

$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $PSScriptRoot
$Out = Join-Path $Root "scriptwander-deploy"
$Tar = Join-Path $Root "scriptwander-deploy.tar.gz"

Write-Host "==> [1/4] Build frontend"
Push-Location (Join-Path $Root "frontend")
npm run build
if ($LASTEXITCODE -ne 0) { throw "frontend build failed" }
Pop-Location

Write-Host "==> [2/4] Package backend"
Push-Location (Join-Path $Root "backend")
mvn -q -DskipTests package
if ($LASTEXITCODE -ne 0) { throw "backend package failed" }
Pop-Location

Write-Host "==> [3/4] Assemble deploy folder"
if (Test-Path $Out) { Remove-Item -Recurse -Force $Out }
New-Item -ItemType Directory -Path (Join-Path $Out "backend") | Out-Null
New-Item -ItemType Directory -Path (Join-Path $Out "frontend") | Out-Null
New-Item -ItemType Directory -Path (Join-Path $Out "db") | Out-Null

$Jar = Get-ChildItem (Join-Path $Root "backend\target") -Filter "*.jar" |
  Where-Object { $_.Name -notlike "*original*" } |
  Select-Object -First 1
if (-not $Jar) { throw "No backend jar found in backend\target" }
Copy-Item $Jar.FullName (Join-Path $Out "backend\app.jar")

Copy-Item (Join-Path $Root "frontend\dist") (Join-Path $Out "frontend") -Recurse
Copy-Item (Join-Path $Root "db\*.sql") (Join-Path $Out "db")
Copy-Item (Join-Path $Root "deploy\install.sh") (Join-Path $Out "install.sh")

$Uploads = Join-Path $Root "backend\data\uploads"
if (Test-Path $Uploads) {
  Copy-Item $Uploads (Join-Path $Out "uploads") -Recurse
}

Write-Host "==> [4/4] Create tar.gz"
if (Test-Path $Tar) { Remove-Item -Force $Tar }
Push-Location $Root
tar -czf $Tar "scriptwander-deploy"
if ($LASTEXITCODE -ne 0) { throw "tar failed" }
Pop-Location

$Size = [math]::Round((Get-Item $Tar).Length / 1MB, 1)
Write-Host ""
Write-Host "Package ready: $Tar ($Size MB)" -ForegroundColor Green
Write-Host "Next steps (replace IP with your server public IP):"
Write-Host "  scp `"$Tar`" root@SERVER_IP:/root/"
Write-Host "  ssh root@SERVER_IP"
Write-Host "  tar -xzf /root/scriptwander-deploy.tar.gz -C /root && cd /root/scriptwander-deploy && sudo bash install.sh"