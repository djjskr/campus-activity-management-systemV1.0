$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
Set-Location -LiteralPath $projectRoot

function Test-DockerEngine {
    try {
        $server = & docker version --format '{{.Server.Version}}' 2>$null
        return ($LASTEXITCODE -eq 0 -and -not [string]::IsNullOrWhiteSpace($server))
    } catch {
        return $false
    }
}

if (-not (Test-DockerEngine)) {
    $desktop = 'C:\Program Files\Docker\Docker\Docker Desktop.exe'
    if (Test-Path -LiteralPath $desktop) {
        Write-Host 'Docker Desktop is not running. Starting Docker Desktop...'
        Start-Process -FilePath $desktop
        for ($i = 0; $i -lt 60; $i++) {
            Start-Sleep -Seconds 2
            if (Test-DockerEngine) { break }
        }
    }
}

if (-not (Test-DockerEngine)) {
    Write-Host 'Docker Engine is not running. Start Docker Desktop and wait for Engine running, then retry.'
    exit 1
}

Write-Host 'Building and starting the Docker Compose services...'
& docker compose up --build -d
if ($LASTEXITCODE -ne 0) {
    Write-Host 'Docker Compose failed. Check the output above.'
    exit 1
}

Write-Host 'Waiting for the frontend to become ready...'
$ready = $false
for ($i = 0; $i -lt 60; $i++) {
    try {
        $response = Invoke-WebRequest -Uri 'http://localhost:8088' -UseBasicParsing -TimeoutSec 2
        if ($response.StatusCode -eq 200) { $ready = $true; break }
    } catch {
    }
    Start-Sleep -Seconds 2
}

Write-Host 'Application URL: http://localhost:8088'
Start-Process 'http://localhost:8088'
if (-not $ready) {
    Write-Host 'Frontend is still starting; reload the page after a few seconds.'
}
