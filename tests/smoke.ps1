param(
    [string]$Base = 'http://localhost:8080'
)

function Fail($msg){ Write-Error $msg; exit 1 }

Write-Output "[smoke] base = $Base"

# Health
try{
    $h = Invoke-RestMethod -Method Get -Uri "$Base/health" -ErrorAction Stop
    Write-Output "[health] $($h | ConvertTo-Json -Depth 5)"
}catch{ Fail "health check failed: $_" }

# Unique user
$user = "smoketest$(Get-Date -UFormat %s)$((Get-Random -Minimum 1000 -Maximum 9999))"
$body = @{ username = $user; password = 'secret' } | ConvertTo-Json

# Register
try{
    $r = Invoke-RestMethod -Method Post -Uri "$Base/auth/register" -Body $body -ContentType 'application/json' -ErrorAction Stop
    Write-Output "[register] $($r | ConvertTo-Json -Depth 5)"
}catch{
    # If already exists, show server response if available
    if ($_.Exception.Response){ $_.Exception.Response.GetResponseStream() | %{ new-object System.IO.StreamReader($_) } | %{ Write-Output "[register] $_" } }
    else { Write-Output "[register] failed: $_" }
}

# Login
try{
    $login = Invoke-RestMethod -Method Post -Uri "$Base/auth/login" -Body $body -ContentType 'application/json' -ErrorAction Stop
    Write-Output "[login] token received"
}catch{ Fail "login failed: $_" }

$token = $login.token
if (-not $token) { Fail "no token in login response" }

# /me
try{
    $me = Invoke-RestMethod -Method Get -Uri "$Base/me" -Headers @{ Authorization = "Bearer $token" } -ErrorAction Stop
    Write-Output "[/me] $($me | ConvertTo-Json -Depth 5)"
}catch{ Fail "/me failed: $_" }

Write-Output '[smoke] SUCCESS'
exit 0
