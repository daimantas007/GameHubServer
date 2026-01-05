$baseUrl = "http://localhost:8080"

Write-Host "=== STEP 1: Login ===" -ForegroundColor Cyan
$loginResponse = curl.exe -s -X POST "$baseUrl/auth/login" `
    -H "Content-Type: application/json" `
    -d '{"username":"deimantas","password":"123"}'

Write-Host $loginResponse

$token = ($loginResponse | ConvertFrom-Json).token
if (-not $token) {
    Write-Host "Failed to get token" -ForegroundColor Red
    exit 1
}

Write-Host "Token: $($token.Substring(0, 50))..." -ForegroundColor Green

Write-Host "`n=== STEP 2: GET /favorites (IDs only) ===" -ForegroundColor Cyan
$favoritesIdResponse = curl.exe -s "$baseUrl/favorites" `
    -H "Authorization: Bearer $token"

Write-Host $favoritesIdResponse

Write-Host "`n=== STEP 3: GET /favorites/resolved (with full game data) ===" -ForegroundColor Cyan
$resolvedResponse = curl.exe -s "$baseUrl/favorites/resolved" `
    -H "Authorization: Bearer $token"

Write-Host $resolvedResponse

Write-Host "`n=== SUCCESS ===" -ForegroundColor Green
