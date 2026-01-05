$base = "http://localhost:8080"
$u = "favtest_4071288e"
$p = "pass123"
$gameId = 999888

# Login
$login = Invoke-RestMethod -Uri "$base/auth/login" -Method Post -ContentType "application/json" -Body (@{username=$u;password=$p} | ConvertTo-Json)
$token = $login.token
$h = @{ Authorization = "Bearer $token" }

# GET initial favorites
Write-Host "Initial favorites:"
$favs1 = Invoke-RestMethod -Uri "$base/favorites" -Headers $h
Write-Host ($favs1 | ConvertTo-Json -Compress)

# POST add favorite
Write-Host "`nAdding favorite $gameId..."
$add = Invoke-RestMethod -Uri "$base/favorites" -Method Post -ContentType "application/json" -Headers $h -Body (@{igdbGameId=$gameId} | ConvertTo-Json)
Write-Host ($add | ConvertTo-Json -Compress)

# GET favorites after add
Write-Host "`nFavorites after add:"
$favs2 = Invoke-RestMethod -Uri "$base/favorites" -Headers $h
Write-Host ($favs2 | ConvertTo-Json -Compress)
