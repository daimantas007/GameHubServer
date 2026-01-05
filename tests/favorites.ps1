Param(
    [string]$BaseUrl = "http://localhost:8080",
    [long]$GameId = 12345
)

function Fail($msg) { Write-Error $msg; exit 1 }

$u = "favtest_" + [System.Guid]::NewGuid().ToString("N").Substring(0,8)
$p = "pass123"

# Register
$reg = Invoke-RestMethod -Uri "$BaseUrl/auth/register" -Method Post -ContentType "application/json" -Body (@{username=$u;password=$p} | ConvertTo-Json)
if ($reg.status -ne "created") { Fail "Register failed: $($reg | ConvertTo-Json -Compress)" }

# Login
$login = Invoke-RestMethod -Uri "$BaseUrl/auth/login" -Method Post -ContentType "application/json" -Body (@{username=$u;password=$p} | ConvertTo-Json)
$token = $login.token
$h = @{ Authorization = "Bearer $token" }

# Initial list
$f1 = Invoke-RestMethod -Uri "$BaseUrl/favorites" -Headers $h
if ($f1.items.Count -ne 0) { Fail "Expected empty favorites, got $($f1.items.Count)" }

# Add favorite
$add = Invoke-RestMethod -Uri "$BaseUrl/favorites" -Method Post -ContentType "application/json" -Headers $h -Body (@{igdbGameId=$GameId} | ConvertTo-Json)
if ($add.status -ne "created") { Fail "Add favorite failed: $($add | ConvertTo-Json -Compress)" }

# List after add
$f2 = Invoke-RestMethod -Uri "$BaseUrl/favorites" -Headers $h
if ($f2.items.Count -ne 1 -or $f2.items[0].igdbGameId -ne $GameId) { Fail "Favorites list mismatch after add" }

# Delete favorite
$del = Invoke-RestMethod -Uri "$BaseUrl/favorites/$GameId" -Method Delete -Headers $h
if ($del.status -ne "deleted") { Fail "Delete favorite failed: $($del | ConvertTo-Json -Compress)" }

# List after delete
$f3 = Invoke-RestMethod -Uri "$BaseUrl/favorites" -Headers $h
if ($f3.items.Count -ne 0) { Fail "Expected empty after delete, got $($f3.items.Count)" }

Write-Host "Favorites CRUD OK for user $u"