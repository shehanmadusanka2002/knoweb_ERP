# Sync existing organization to Ginuma
# Usage: .\sync-org.ps1 18

param(
    [Parameter(Mandatory=$true)]
    [int]$OrgId
)

Write-Host "Syncing organization $OrgId to Ginuma..." -ForegroundColor Cyan

try {
    $response = Invoke-RestMethod `
        -Uri "http://localhost:8080/api/superadmin/companies/sync/$OrgId" `
        -Method POST `
        -ContentType "application/json"
    
    Write-Host "✅ Success!" -ForegroundColor Green
    Write-Host "Company ID: $($response.companyId)" -ForegroundColor Yellow
    Write-Host "Message: $($response.message)" -ForegroundColor Yellow
    
} catch {
    Write-Host "❌ Failed to sync!" -ForegroundColor Red
    Write-Host "Error: $_" -ForegroundColor Red
}
