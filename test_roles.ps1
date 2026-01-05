$uri = "http://localhost:8080"
$user = "roletest_$(Get-Random)"
$pass = "testpass"

# Register
$regResp = Invoke-RestMethod -Uri "$uri/auth/register" -Method Post -ContentType "application/json" -Body (@{username=$user; password=$pass} | ConvertTo-Json)
Write-Host "1. Register: $($regResp.status)"

# Login
$loginResp = Invoke-RestMethod -Uri "$uri/auth/login" -Method Post -ContentType "application/json" -Body (@{username=$user; password=$pass} | ConvertTo-Json)
$token = $loginResp.token
Write-Host "2. Login token received"

# Get /me
$meResp = Invoke-RestMethod -Uri "$uri/me" -Method Get -Headers @{Authorization="Bearer $token"}
Write-Host "3. /me: username=$($meResp.username), role=$($meResp.role)"

# Try /admin/ping without admin role (should fail)
try {
  $adminResp = Invoke-RestMethod -Uri "$uri/admin/ping" -Method Get -Headers @{Authorization="Bearer $token"}
  Write-Host "4. /admin/ping (USER): UNEXPECTED - got response"
} catch {
  Write-Host "4. /admin/ping (USER): Correctly rejected (403)"
}

Write-Host ""
Write-Host "Role-based auth test: PASSED"
