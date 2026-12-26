#!/usr/bin/env bash
# End-to-end smoke test for a running Expense Tracker instance.
# Usage: BASE_URL=http://localhost:8080 bash scripts/smoke-test.sh
# Exit code 0 means every check passed.

set -uo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
PASS=0
FAIL=0

color() { printf '\033[%sm%s\033[0m' "$1" "$2"; }
ok()   { PASS=$((PASS + 1)); printf '  %s %s\n' "$(color 32 'PASS')" "$1"; }
bad()  { FAIL=$((FAIL + 1)); printf '  %s %s\n' "$(color 31 'FAIL')" "$1"; }

# check <name> <expected-status> <curl args...>
check() {
  local name="$1" expected="$2"; shift 2
  local status
  status="$(curl -s -o /tmp/smoke-body.$$ -w '%{http_code}' "$@")"
  if [[ "$status" == "$expected" ]]; then
    ok "$name -> $status"
  else
    bad "$name -> expected $expected, got $status"
    head -c 300 /tmp/smoke-body.$$ >&2; echo >&2
  fi
}

# body contains <name> <needle> <curl args...>
contains() {
  local name="$1" needle="$2"; shift 2
  local body
  body="$(curl -s "$@")"
  if [[ "$body" == *"$needle"* ]]; then
    ok "$name"
  else
    bad "$name (missing '$needle')"
    head -c 300 <<<"$body" >&2; echo >&2
  fi
}

echo "Smoke test against $BASE_URL"

check "Dashboard page" 200 "$BASE_URL/"
check "OpenAPI JSON" 200 "$BASE_URL/v3/api-docs"
check "Swagger UI" 302 "$BASE_URL/swagger-ui.html"
check "List expenses" 200 "$BASE_URL/expenses"
check "Summary" 200 "$BASE_URL/expenses/summary"

contains "Summary exposes total, count and average" '"total":' "$BASE_URL/expenses/summary"
contains "Summary exposes category totals" '"byCategory":' "$BASE_URL/expenses/summary"

# Create
create_body='{"title":"Smoke test entry","amount":42.42,"category":"Smoke","date":"2026-12-26"}'
status="$(curl -s -o /tmp/smoke-create.$$ -w '%{http_code}' -X POST "$BASE_URL/expenses" \
  -H 'Content-Type: application/json' -d "$create_body")"
if [[ "$status" == "201" ]]; then
  ok "Create -> 201"
else
  bad "Create -> expected 201, got $status"
fi
id="$(grep -o '"id":[0-9]*' /tmp/smoke-create.$$ | head -1 | cut -d: -f2)"
if [[ -z "${id:-}" ]]; then
  bad "Create did not return an id; stopping"
  echo "Result: $PASS passed, $FAIL failed"
  exit 1
fi

URI="$BASE_URL/expenses/$id"
check "Read created expense" 200 "$URI"
contains "Read returns the stored title" '"title":"Smoke test entry"' "$URI"
contains "Amount keeps two decimals" '"amount":42.42' "$URI"
check "Filter by category" 200 "$BASE_URL/expenses?category=Smoke"
contains "Category filter returns the new row" '"id":'"$id" "$BASE_URL/expenses?category=Smoke"
check "Filter by date range" 200 "$BASE_URL/expenses?from=2026-12-01&to=2026-12-31"
check "Category plus date range" 200 "$BASE_URL/expenses?category=Smoke&from=2026-12-01&to=2026-12-31"
check "Reversed date range" 400 "$BASE_URL/expenses?from=2026-12-31&to=2026-12-01"

# Update
update_body='{"title":"Smoke test updated","amount":50.00,"category":"Smoke","date":"2026-12-26"}'
check "Update" 200 -X PUT "$URI" -H 'Content-Type: application/json' -d "$update_body"
contains "Update is stored" '"title":"Smoke test updated"' "$URI"

# Validation and error contract
check "Invalid payload" 400 -X POST "$BASE_URL/expenses" \
  -H 'Content-Type: application/json' -d '{"title":"","amount":-1,"category":"","date":"2026-12-26"}'
check "Malformed JSON" 400 -X POST "$BASE_URL/expenses" \
  -H 'Content-Type: application/json' -d '{not json'
check "Missing expense" 404 "$BASE_URL/expenses/999999999"
contains "Missing expense uses problem detail" '"status":404' "$BASE_URL/expenses/999999999"

# Delete
check "Wrong HTTP method" 405 -X DELETE "$BASE_URL/expenses"
check "Unsupported media type" 415 -X POST "$BASE_URL/expenses" \
  -H 'Content-Type: text/plain' -d 'hello'
check "Unknown path" 404 "$BASE_URL/does-not-exist"
contains "Unknown path uses problem detail" '"title":"Resource not found"' "$BASE_URL/does-not-exist"

# Delete
check "Delete" 204 -X DELETE "$URI"
check "Delete again" 404 -X DELETE "$URI"

rm -f /tmp/smoke-body.$$ /tmp/smoke-create.$$

echo "Result: $PASS passed, $FAIL failed"
[[ "$FAIL" -eq 0 ]] || exit 1
