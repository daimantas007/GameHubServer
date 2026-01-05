$base = "http://localhost:8080"
$u = "favtest_4071288e"
$p = "pass123"

# Login
$login = Invoke-RestMethod -Uri "$base/auth/login" -Method Post -ContentType "application/json" -Body (@{username=$u;password=$p} | ConvertTo-Json)
$token = $login.token

# GET /favorites
$h = @{ Authorization = "Bearer $token" }
$favs = Invoke-RestMethod -Uri "$base/favorites" -Headers $h
Write-Host "GET /favorites:"
Write-Host ($favs | ConvertTo-Json -Compress)
