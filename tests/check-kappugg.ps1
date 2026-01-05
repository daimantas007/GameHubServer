$base = "http://localhost:8080"
$u = "kappugg"
$p = "12345"

# Register (jei dar nesukurtas)
Write-Host "Registering $u..."
try {
    $reg = Invoke-RestMethod -Uri "$base/auth/register" -Method Post -ContentType "application/json" -Body (@{username=$u;password=$p} | ConvertTo-Json)
    Write-Host "Register: $($reg | ConvertTo-Json -Compress)"
} catch {
    Write-Host "Register error (gal jau egzistuoja): $($_.Exception.Message)"
}

# Login
Write-Host "`nLogin $u..."
$login = Invoke-RestMethod -Uri "$base/auth/login" -Method Post -ContentType "application/json" -Body (@{username=$u;password=$p} | ConvertTo-Json)
$token = $login.token
Write-Host "Token: $($token.Substring(0,20))..."

# Get favorites
Write-Host "`nGet favorites for $u..."
$h = @{ Authorization = "Bearer $token" }
$favs = Invoke-RestMethod -Uri "$base/favorites" -Headers $h
Write-Host ($favs | ConvertTo-Json -Compress)
