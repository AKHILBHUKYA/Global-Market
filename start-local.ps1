$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $PSScriptRoot).Path
$logs = Join-Path $root 'work\local-logs'
$pidFile = Join-Path $root 'work\local-service-pids.json'
$dbPort = if ($env:POSTGRES_PORT) { [int]$env:POSTGRES_PORT } else { 5433 }
if (-not $env:POSTGRES_PORT) { $env:POSTGRES_PORT = [string]$dbPort }
New-Item -ItemType Directory -Path $logs -Force | Out-Null
if (Test-Path $pidFile) {
    foreach ($oldService in (Get-Content $pidFile -Raw | ConvertFrom-Json)) {
        $oldProcess = Get-CimInstance Win32_Process -Filter "ProcessId = $($oldService.Pid)" -ErrorAction SilentlyContinue
        if ($oldProcess -and ($oldProcess.CommandLine.Contains($root) -or
                ($oldService.Name -eq 'web' -and $oldProcess.Name -eq 'cmd.exe' -and $oldProcess.CommandLine -match 'npm run dev'))) {
            Stop-Process -Id $oldService.Pid -Force -ErrorAction SilentlyContinue
        }
    }
    Remove-Item -LiteralPath $pidFile -Force
}
Get-CimInstance Win32_Process | Where-Object {
    $_.Name -eq 'java.exe' -and $_.CommandLine -and $_.CommandLine.Contains($root) -and $_.CommandLine.Contains('-jar')
} | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
$webModules = Join-Path $root 'web\node_modules'
Get-CimInstance Win32_Process | Where-Object {
    $_.Name -in @('node.exe', 'esbuild.exe') -and $_.CommandLine -and $_.CommandLine.Contains($webModules)
} | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }

Write-Host 'Starting PostgreSQL...'
docker compose -f (Join-Path $root 'docker-compose.yml') up -d postgres redis
if ($LASTEXITCODE -ne 0) { throw 'Docker Compose could not start PostgreSQL.' }

$dbReady = $false
for ($attempt = 0; $attempt -lt 40; $attempt++) {
    $health = docker inspect --format '{{.State.Health.Status}}' global-commerce-postgres 2>$null
    if ($health -eq 'healthy') { $dbReady = $true; break }
    Start-Sleep -Seconds 2
}
if (-not $dbReady) { throw 'PostgreSQL did not become healthy. Check Docker Desktop and container logs.' }
$redisReady = $false
for ($attempt = 0; $attempt -lt 40; $attempt++) {
    $redisHealth = docker inspect --format '{{.State.Health.Status}}' global-commerce-redis 2>$null
    if ($redisHealth -eq 'healthy') { $redisReady = $true; break }
    Start-Sleep -Seconds 2
}
if (-not $redisReady) { throw 'Redis did not become healthy. Check Docker Desktop and container logs.' }

Write-Host 'Building the three backend services...'
Push-Location $root
try { mvn -B package -DskipTests } finally { Pop-Location }
if ($LASTEXITCODE -ne 0) { throw 'Maven packaging failed; services were not started.' }

$env:DB_URL = "jdbc:postgresql://localhost:$dbPort/globalcommerce"
$env:DB_USERNAME = 'globalcommerce'
$env:DB_PASSWORD = 'local-dev-only-change-me'
$env:JWT_SECRET = 'local-development-only-secret-change-before-deployment-0123456789'
$env:SPRING_DATA_REDIS_PORT = if ($env:REDIS_PORT) { $env:REDIS_PORT } else { '6379' }
$serviceModules = @('services\identity-service', 'services\catalog-service', 'services\order-service')
$started = @()
$servicePorts = @{}
$portCursor = 8080
foreach ($module in $serviceModules) {
    $target = Join-Path (Join-Path $root $module) 'target'
    $jar = Get-ChildItem $target -Filter '*.jar' | Where-Object { $_.Name -notmatch '(original|sources|javadoc)' } | Select-Object -First 1
    if (-not $jar) { throw "No runnable service jar found under $target" }
    $name = Split-Path $module -Leaf
    while (Get-NetTCPConnection -State Listen -LocalPort $portCursor -ErrorAction SilentlyContinue) { $portCursor++ }
    $port = $portCursor
    $portCursor++
    $servicePorts[$name] = $port
    switch ($name) {
        'identity-service' { $env:VITE_IDENTITY_API_TARGET = "http://localhost:$port" }
        'catalog-service' { $env:VITE_CATALOG_API_TARGET = "http://localhost:$port" }
        'order-service' { $env:VITE_ORDER_API_TARGET = "http://localhost:$port" }
    }
    $env:SERVER_PORT = [string]$port
    $quotedJar = '"' + $jar.FullName + '"'
    $process = Start-Process -FilePath 'java' -ArgumentList @('-jar', $quotedJar) -WorkingDirectory $root -WindowStyle Hidden -RedirectStandardOutput (Join-Path $logs "$name.out.log") -RedirectStandardError (Join-Path $logs "$name.err.log") -PassThru
    $started += [pscustomobject]@{ Name = $name; Pid = $process.Id }
    $started | ConvertTo-Json | Set-Content $pidFile
    Write-Host "Started $name (PID $($process.Id)); waiting for health..."
    $healthy = $false
    for ($attempt = 0; $attempt -lt 60; $attempt++) {
        if ($process.HasExited) { break }
        try {
            $response = Invoke-RestMethod -Uri "http://localhost:$port/actuator/health" -TimeoutSec 2
            if ($response.status -eq 'UP') { $healthy = $true; break }
        } catch { }
        Start-Sleep -Seconds 2
    }
    if (-not $healthy) {
        $started | ConvertTo-Json | Set-Content (Join-Path $root 'work\local-service-pids.json')
        throw "$name did not become healthy. Check work\local-logs\$name.err.log"
    }
}

$webPort = 5173
while (Get-NetTCPConnection -State Listen -LocalPort $webPort -ErrorAction SilentlyContinue) { $webPort++ }
$env:VITE_PORT = [string]$webPort
$web = Start-Process -FilePath 'cmd.exe' -ArgumentList @('/c', 'npm run dev -- --host 127.0.0.1 --strictPort') -WorkingDirectory (Join-Path $root 'web') -WindowStyle Hidden -RedirectStandardOutput (Join-Path $logs 'web.out.log') -RedirectStandardError (Join-Path $logs 'web.err.log') -PassThru
$started += [pscustomobject]@{ Name = 'web'; Pid = $web.Id }
$started | ConvertTo-Json | Set-Content $pidFile
Write-Host 'Local development stack started.'
Write-Host "Storefront: http://localhost:$webPort"
Write-Host "Identity:   http://localhost:$($servicePorts['identity-service'])/actuator/health"
Write-Host "Catalog:    http://localhost:$($servicePorts['catalog-service'])/actuator/health"
Write-Host "Orders:     http://localhost:$($servicePorts['order-service'])/actuator/health"
Write-Host 'Stop with .\stop-local.ps1. The local JWT/database credentials are for development only.'
