#!/usr/bin/env bash
set -euo pipefail
BASE=${1:-http://localhost:8080}

echo "[smoke] base=$BASE"

echo "[health]"
curl -sS "$BASE/health" || { echo "health failed"; exit 1; }

U="smoketest$(date +%s)$RANDOM"

echo "[register] user=$U"
REG=$(curl -sS -w "\n%{http_code}" -X POST "$BASE/auth/register" -H "Content-Type: application/json" -d "{\"username\":\"$U\",\"password\":\"secret\"}")
BODY=$(echo "$REG" | sed -n '1,$p' | sed '$d')
CODE=$(echo "$REG" | tail -n1)
echo "status=$CODE body=$BODY"

echo "[login]"
LOGIN=$(curl -sS -X POST "$BASE/auth/login" -H "Content-Type: application/json" -d "{\"username\":\"$U\",\"password\":\"secret\"}")

# try jq, fallback to simple extraction
if command -v jq >/dev/null 2>&1; then
  TOKEN=$(echo "$LOGIN" | jq -r .token)
else
  TOKEN=$(echo "$LOGIN" | sed -n 's/.*"token"\s*:\s*"\([^"]*\)".*/\1/p')
fi

if [ -z "$TOKEN" ]; then
  echo "login failed: $LOGIN"; exit 1
fi

echo "[token] ${TOKEN:0:40}..."

echo "[/me]"
curl -sS -H "Authorization: Bearer $TOKEN" "$BASE/me" || { echo "/me failed"; exit 1; }

echo "[smoke] SUCCESS"
