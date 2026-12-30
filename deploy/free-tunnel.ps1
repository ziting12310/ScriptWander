# Free temporary public link via Cloudflare Quick Tunnel (no account, no quota)
# Exposes local Vite dev server (5173), which proxies /api to local backend (8080).
# Usage: powershell -ExecutionPolicy Bypass -File deploy\free-tunnel.ps1
# Keep backend 8080 and frontend 5173 running, and keep this window open.

$ErrorActionPreference = "Stop"
$Dir = Join-Path $env:LOCALAPPDATA "scriptwander-tools"
$Exe = Join-Path $Dir "cloudflared.exe"

try {
  Invoke-WebRequest -Uri "http://localhost:5173" -TimeoutSec 5 -UseBasicParsing | Out-Null
} catch {
  Write-Host "localhost:5173 is not running. Start backend (8080) and frontend (npm run dev) first." -ForegroundColor Yellow
  exit 1
}

if (-not (Test-Path $Exe)) {
  Write-Host "Downloading cloudflared (first run only)..."
  New-Item -ItemType Directory -Force -Path $Dir | Out-Null
  Invoke-WebRequest -Uri "https://github.com/cloudflare/cloudflared/releases/latest/download/cloudflared-windows-amd64.exe" -OutFile $Exe
}

Write-Host "Starting free public tunnel to http://localhost:5173 ..." -ForegroundColor Cyan
Write-Host "Copy the https://xxxx.trycloudflare.com address shown below. Keep this window open during demo." -ForegroundColor Green
& $Exe tunnel --url http://localhost:5173 --no-autoupdate