<#
.SYNOPSIS
    Fetches an OAuth2 access token from the local Keycloak realm for development and testing.
.EXAMPLE
    $token = .\infrastructure\scripts\get-dev-token.ps1 -Username customer1
    .\infrastructure\scripts\get-dev-token.ps1 -Username admin1 -ShowClaims
    .\infrastructure\scripts\get-dev-token.ps1 -ServiceAccount
#>
[CmdletBinding()]
param(
    [Parameter(Position = 0)]
    [string]$Username = "customer1",

    [Parameter(Position = 1)]
    [string]$Password = "DevPass123!",

    [string]$KeycloakIssuerUri = $(if ($env:KEYCLOAK_ISSUER_URI) { $env:KEYCLOAK_ISSUER_URI } else { "http://localhost:8088/realms/ecommerce" }),

    [string]$ClientId = "ecommerce-dev-cli",

    [string]$ClientSecret = "",

    [switch]$ServiceAccount,

    [switch]$ShowClaims
)

$ErrorActionPreference = "Stop"

$tokenEndpoint = "$($KeycloakIssuerUri.TrimEnd('/'))/protocol/openid-connect/token"

if ($ServiceAccount) {
    $effectiveClientId = if ($ClientId -eq "ecommerce-dev-cli") { "ecommerce-service-client" } else { $ClientId }
    $effectiveSecret = if ($ClientSecret) { $ClientSecret } elseif ($env:KEYCLOAK_SERVICE_CLIENT_SECRET) { $env:KEYCLOAK_SERVICE_CLIENT_SECRET } else { "ecommerce-service-local-secret" }
    $body = @{
        grant_type    = "client_credentials"
        client_id     = $effectiveClientId
        client_secret = $effectiveSecret
    }
}
else {
    $body = @{
        grant_type = "password"
        client_id  = $ClientId
        username   = $Username
        password   = $Password
    }
    if ($ClientSecret) {
        $body["client_secret"] = $ClientSecret
    }
}

try {
    $response = Invoke-RestMethod -Method Post -Uri $tokenEndpoint -ContentType "application/x-www-form-urlencoded" -Body $body
}
catch {
    Write-Error "Failed to obtain token from $tokenEndpoint : $($_.Exception.Message)"
    exit 1
}

if (-not $response.access_token) {
    Write-Error "Keycloak response did not include an access_token."
    exit 1
}

if ($ShowClaims) {
    $parts = $response.access_token.Split(".")
    if ($parts.Length -ge 2) {
        $payload = $parts[1].Replace("-", "+").Replace("_", "/")
        switch ($payload.Length % 4) {
            2 { $payload += "==" }
            3 { $payload += "=" }
        }
        $json = [System.Text.Encoding]::UTF8.GetString([System.Convert]::FromBase64String($payload))
        Write-Host "--- JWT Claims ---" -ForegroundColor Cyan
        Write-Host $json
        Write-Host "--- Access Token ---" -ForegroundColor Cyan
    }
}

Write-Output $response.access_token
