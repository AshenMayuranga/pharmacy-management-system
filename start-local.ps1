# Pharmacy Management System — Local Startup Script
# Run from D:\pharmacy-management-system\
# Prerequisites: Java 17+, PostgreSQL on :5432, Kafka on :9092

$backendDir = "$PSScriptRoot\backend"
$gradlew    = "$backendDir\gradlew.bat"

$services = @(
    "service-registry",
    "api-gateway",
    "auth-service",
    "medicine-service",
    "inventory-service",
    "prescription-service",
    "patient-service",
    "sales-service",
    "supplier-service",
    "notification-service",
    "report-service"
)

Write-Host "=== Starting Pharmacy Management System (local) ===" -ForegroundColor Cyan

foreach ($svc in $services) {
    Write-Host "`nStarting $svc ..." -ForegroundColor Yellow
    Start-Process -FilePath "cmd.exe" `
        -ArgumentList "/k title $svc && cd /d `"$backendDir`" && gradlew.bat :${svc}:bootRun" `
        -WorkingDirectory $backendDir

    if ($svc -eq "service-registry") {
        Write-Host "  Waiting 15s for Eureka to come up..." -ForegroundColor DarkGray
        Start-Sleep -Seconds 15
    } else {
        Start-Sleep -Seconds 5
    }
}

Write-Host "`n=== All services launched in separate windows ===" -ForegroundColor Green
Write-Host "  Eureka dashboard : http://localhost:8761"
Write-Host "  API Gateway      : http://localhost:8080"
Write-Host ""
Write-Host "To start the frontend, open a new terminal and run:"
Write-Host "  cd frontend && npm run dev"
