$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $PSScriptRoot
$parentDir = Split-Path -Parent $projectRoot
$envRoot = Join-Path $parentDir '环境'
$frontend = Join-Path $projectRoot 'campus-activity-frontend'
$backend = Join-Path $projectRoot 'campus-activity-backend'

$nodePath = Join-Path $envRoot 'tools\node'
if (Test-Path -LiteralPath $nodePath) {
    $env:Path = "$nodePath;$env:Path"
}
$npm = Join-Path $nodePath 'npm.cmd'
if (-not (Test-Path -LiteralPath $npm)) {
    $npm = 'npm'
}
$mvn = Join-Path $envRoot 'tools\maven\bin\mvn.cmd'
if (-not (Test-Path -LiteralPath $mvn)) {
    $mvn = 'mvn'
}
$jdkHome = Join-Path $envRoot 'tools\jdk21'
if (Test-Path -LiteralPath $jdkHome) {
    $env:JAVA_HOME = $jdkHome
}
$repo = Join-Path $envRoot 'm2'

Write-Host '[1/3] Building frontend...'
Push-Location -LiteralPath $frontend
try {
    & $npm run build
    if ($LASTEXITCODE -ne 0) { throw '前端构建失败' }
} finally {
    Pop-Location
}

Write-Host '[2/3] Copying frontend dist into backend static resources...'
$dist = Join-Path $frontend 'dist'
$static = Join-Path $backend 'src\main\resources\static'
Copy-Item -Path (Join-Path $dist '*') -Destination $static -Recurse -Force

Write-Host '[3/3] Packaging backend...'
Push-Location -LiteralPath $backend
try {
    & $mvn -B -ntp "-Dmaven.repo.local=$repo" -DskipTests package
    if ($LASTEXITCODE -ne 0) { throw '后端打包失败' }
} finally {
    Pop-Location
}

Write-Host 'Build finished: campus-activity-backend\target\campus-activity-backend-1.0.0.jar'
