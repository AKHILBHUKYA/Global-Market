$ErrorActionPreference = 'Stop'
$container = docker ps --filter 'name=^/global-commerce-postgres$' --format '{{.Names}}'
if (-not $container) { throw 'Start the local project first with .\start-local.ps1; PostgreSQL container global-commerce-postgres is not running.' }
$sqlPath = Join-Path $PSScriptRoot 'demo-catalog.sql'
$remotePath = '/tmp/global-market-demo-catalog.sql'
docker cp $sqlPath "${container}:$remotePath"
if ($LASTEXITCODE -ne 0) { throw 'Could not copy demo catalog SQL into PostgreSQL container.' }
docker exec $container psql -v ON_ERROR_STOP=1 -U globalcommerce -d globalcommerce -f $remotePath
if ($LASTEXITCODE -ne 0) { throw 'Demo catalog insert failed; review the SQL output above.' }
Write-Host 'Global Market demo catalog is ready (8 products, 4 categories).'
