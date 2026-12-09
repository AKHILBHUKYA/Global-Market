$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $PSScriptRoot).Path
$pidFile = Join-Path $root 'work\local-service-pids.json'
if (Test-Path $pidFile) {
    $services = Get-Content $pidFile -Raw | ConvertFrom-Json
    foreach ($service in $services) {
        $process = Get-CimInstance Win32_Process -Filter "ProcessId = $($service.Pid)" -ErrorAction SilentlyContinue
        if ($process -and ($process.CommandLine.Contains($root) -or
                ($service.Name -eq 'web' -and $process.Name -eq 'cmd.exe' -and $process.CommandLine -match 'npm run dev'))) {
            Stop-Process -Id $service.Pid -Force -ErrorAction SilentlyContinue
            Write-Host "Stopped $($service.Name)."
        }
    }
    Remove-Item -LiteralPath $pidFile -Force
} else { Write-Host 'No saved local service process list; checking for scoped project processes.' }
Get-CimInstance Win32_Process | Where-Object {
    $_.Name -eq 'java.exe' -and $_.CommandLine -and $_.CommandLine.Contains($root) -and $_.CommandLine.Contains('-jar')
} | ForEach-Object {
    Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue
}
$webModules = Join-Path $root 'web\node_modules'
Get-CimInstance Win32_Process | Where-Object {
    $_.Name -in @('node.exe', 'esbuild.exe') -and $_.CommandLine -and $_.CommandLine.Contains($webModules)
} | ForEach-Object {
    Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue
}
Write-Host 'PostgreSQL remains available. Stop it with docker compose down when you no longer need the local database.'
