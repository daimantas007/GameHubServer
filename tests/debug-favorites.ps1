$base = "http://localhost:8080"
$u = "kappugg"
$p = "12345"

# 1. Register/Login
Write-Host "=== STEP 1: Login ==="
try {
    Invoke-RestMethod -Uri "$base/auth/register" -Method Post -ContentType "application/json" -Body (@{username=$u;password=$p} | ConvertTo-Json) | Out-Null
} catch { }

$login = Invoke-RestMethod -Uri "$base/auth/login" -Method Post -ContentType "application/json" -Body (@{username=$u;password=$p} | ConvertTo-Json)
$token = $login.token
Write-Host "Token received: $($token.Substring(0,20))..."
$h = @{ Authorization = "Bearer $token" }

# 2. Check /me endpoint (validate auth + get user info)
Write-Host "`n=== STEP 2: /me endpoint (validate auth) ==="
$me = Invoke-RestMethod -Uri "$base/me" -Headers $h
Write-Host "User info: $($me | ConvertTo-Json -Compress)"

# 3. Get favorites
Write-Host "`n=== STEP 3: GET /favorites ==="
$favs = Invoke-RestMethod -Uri "$base/favorites" -Headers $h
Write-Host "Favorites: $($favs | ConvertTo-Json -Compress)"
Write-Host "Items count: $($favs.items.Count)"

# 4. Add a favorite
Write-Host "`n=== STEP 4: POST /favorites (add game 111222) ==="
$add = Invoke-RestMethod -Uri "$base/favorites" -Method Post -ContentType "application/json" -Headers $h -Body (@{igdbGameId=111222} | ConvertTo-Json)
Write-Host "Add response: $($add | ConvertTo-Json -Compress)"

# 5. Get favorites again
Write-Host "`n=== STEP 5: GET /favorites after add ==="
$favs2 = Invoke-RestMethod -Uri "$base/favorites" -Headers $h
Write-Host "Favorites: $($favs2 | ConvertTo-Json -Compress)"
Write-Host "Items count: $($favs2.items.Count)"
