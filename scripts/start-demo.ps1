$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $PSScriptRoot
$parentDir = Split-Path -Parent $projectRoot
$envRoot = Join-Path $parentDir '环境'

# 如果项目旁边有课程提供的便携环境，则优先启动其中的 MySQL 和 JDK 21。
$mysqlStart = Join-Path $envRoot 'mysql-start.cmd'
if (Test-Path -LiteralPath $mysqlStart) {
    & $mysqlStart --no-pause
}

$javaExe = Join-Path $envRoot 'tools\jdk21\bin\java.exe'
if (-not (Test-Path -LiteralPath $javaExe)) {
    $javaExe = 'java'
}

$jarPath = Join-Path $projectRoot 'campus-activity-backend\target\campus-activity-backend-1.0.0.jar'
if (-not (Test-Path -LiteralPath $jarPath)) {
    throw "未找到后端 jar：$jarPath。请先在 campus-activity-backend 目录执行 mvn -DskipTests package。"
}

$env:APP_UPLOAD_DIR = Join-Path $projectRoot 'campus-activity-backend\uploads'
$env:APP_FRONTEND_URL = 'http://localhost:8090'
$jdkHome = Join-Path $envRoot 'tools\jdk21'
if (Test-Path -LiteralPath (Join-Path $jdkHome 'bin\java.exe')) {
    $env:JAVA_HOME = $jdkHome
}

Write-Host '正在启动校园活动报名与管理系统 V1.0 ...'
Write-Host '访问地址：http://localhost:8090'
Write-Host '接口文档：http://localhost:8090/doc.html'
Set-Location -LiteralPath (Join-Path $projectRoot 'campus-activity-backend')
& $javaExe -jar $jarPath
