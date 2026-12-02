<#
.SYNOPSIS
    Verifies PostgreSQL readiness, ensures all isolated databases exist, and optionally runs Flyway migrations.
.EXAMPLE
    .\infrastructure\scripts\migrate-all.ps1
    .\infrastructure\scripts\migrate-all.ps1 -ApplyFlyway
#>
[CmdletBinding()]
param(
    [string]$ContainerName = "ecommerce-postgres",
    [string]$PostgresUser = $(if ($env:POSTGRES_USER) { $env:POSTGRES_USER } else { "ecommerce_local" }),
    [string]$PostgresPassword = $(if ($env:POSTGRES_PASSWORD) { $env:POSTGRES_PASSWORD } else { "replace-with-local-dev-password" }),
    [string]$PostgresPort = $(if ($env:POSTGRES_PORT) { $env:POSTGRES_PORT } else { "5432" }),
    [int]$TimeoutSeconds = 60,
    [switch]$ApplyFlyway
)

$ErrorActionPreference = "Stop"

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$backendDir = Resolve-Path (Join-Path $scriptDir "..\..")
$initSqlPath = Join-Path $backendDir "infrastructure\database\init\01-create-databases.sql"

$serviceDatabases = [ordered]@{
    "customer-service"     = "customer_db"
    "catalog-service"      = "catalog_db"
    "inventory-service"    = "inventory_db"
    "pricing-service"      = "pricing_db"
    "promotion-service"    = "promotion_db"
    "order-service"        = "order_db"
    "payment-service"      = "payment_db"
    "shipping-service"     = "shipping_db"
    "notification-service" = "notification_db"
    "review-service"       = "review_db"
    "admin-service"        = "admin_db"
}
$allDatabases = @($serviceDatabases.Values) + @("keycloak_db")

Write-Host "Waiting for PostgreSQL container '$ContainerName' to become ready..." -ForegroundColor Cyan
$deadline = (Get-Date).AddSeconds($TimeoutSeconds)
$ready = $false
while ((Get-Date) -lt $deadline) {
    docker exec $ContainerName pg_isready -U $PostgresUser -d postgres *> $null
    if ($LASTEXITCODE -eq 0) {
        $ready = $true
        break
    }
    Start-Sleep -Seconds 2
}

if (-not $ready) {
    Write-Error "PostgreSQL container '$ContainerName' did not become ready within $TimeoutSeconds seconds."
    exit 1
}

Write-Host "PostgreSQL is ready. Ensuring all isolated databases exist..." -ForegroundColor Green
Get-Content -Raw -Path $initSqlPath | docker exec -i $ContainerName psql -v ON_ERROR_STOP=1 -U $PostgresUser -d postgres | Out-Null

$existingDbs = docker exec $ContainerName psql -U $PostgresUser -d postgres -tAc "SELECT datname FROM pg_database WHERE datistemplate = false;"
$existingSet = [System.Collections.Generic.HashSet[string]]::new([string[]]($existingDbs -split "\r?\n" | Where-Object { $_ -ne "" }))

$missing = @()
foreach ($db in $allDatabases) {
    if ($existingSet.Contains($db)) {
        Write-Host "  [OK] Database '$db' exists"
    }
    else {
        Write-Host "  [MISSING] Database '$db'" -ForegroundColor Red
        $missing += $db
    }
}

if ($missing.Count -gt 0) {
    Write-Error "Missing databases: $($missing -join ', ')"
    exit 1
}

Write-Host ""
Write-Host "Checking Flyway migration scripts across PostgreSQL services:" -ForegroundColor Cyan
foreach ($entry in $serviceDatabases.GetEnumerator()) {
    $svc = $entry.Key
    $db = $entry.Value
    $migrationDir = Join-Path $backendDir "services\$svc\src\main\resources\db\migration"
    $scripts = @()
    if (Test-Path $migrationDir) {
        $scripts = Get-ChildItem -Path $migrationDir -Filter "V*.sql" | Sort-Object Name
    }
    Write-Host "  $svc -> $db ($($scripts.Count) migration(s): $(($scripts | ForEach-Object { $_.Name }) -join ', '))"

    if ($ApplyFlyway -and $scripts.Count -gt 0) {
        $url = "jdbc:postgresql://host.docker.internal:${PostgresPort}/${db}"
        docker run --rm --add-host=host.docker.internal:host-gateway `
            -v "${migrationDir}:/flyway/sql:ro" `
            flyway/flyway:11 `
            "-url=$url" "-user=$PostgresUser" "-password=$PostgresPassword" migrate
        if ($LASTEXITCODE -ne 0) {
            Write-Error "Flyway migration failed for $svc ($db)."
            exit 1
        }
    }
}

if (-not $ApplyFlyway) {
    Write-Host ""
    Write-Host "Note: Spring Boot runs Flyway automatically on service startup. Pass -ApplyFlyway to execute migrations standalone via Docker." -ForegroundColor Yellow
}
