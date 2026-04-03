param(
  [string]$BaseUrl = "http://localhost:8080",
  [string]$Task = "Create a Java agent learning path"
)

$ErrorActionPreference = "Stop"

function Step($msg) {
  Write-Host ""
  Write-Host "==> $msg" -ForegroundColor Cyan
}

function Fail($msg) {
  Write-Host ""
  Write-Host "[FAIL] $msg" -ForegroundColor Red
  exit 1
}

try {
  Step "1) Health check"
  $health = Invoke-RestMethod -Method Get -Uri "$BaseUrl/actuator/health"
  if ($null -eq $health.status -or $health.status -ne "UP") {
    Fail "Health check failed: status=$($health.status)"
  }
  Write-Host "[OK] health=UP" -ForegroundColor Green

  Step "2) Main API /api/agent/run"
  $body = @{ task = $Task } | ConvertTo-Json -Depth 5
  $run = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/agent/run" -ContentType "application/json; charset=utf-8" -Body $body

  if ([string]::IsNullOrWhiteSpace($run.requestId)) { Fail "run missing requestId" }
  if ([string]::IsNullOrWhiteSpace($run.traceId))   { Fail "run missing traceId" }
  if ([string]::IsNullOrWhiteSpace($run.result))    { Fail "run missing result" }

  Write-Host "[OK] requestId=$($run.requestId)"
  Write-Host "[OK] traceId=$($run.traceId)"
  Write-Host "[OK] result=$($run.result)"

  Step "3) Audit API /api/agent/audit/{requestId}"
  $audit = Invoke-RestMethod -Method Get -Uri "$BaseUrl/api/agent/audit/$($run.requestId)"

  if ($null -eq $audit) { Fail "audit response is empty" }

  $decision = $audit.status
  $hitRules = $audit.hitRules
  $summary  = $audit.summary

  Write-Host "[OK] status=$decision"
  Write-Host "[OK] hitRules=$($hitRules -join ',')"
  Write-Host "[OK] summary=$summary"

  Step "4) Verification result"
  if ($decision -eq "GO" -or $decision -eq "NO_GO") {
    Write-Host "[PASS] Smoke test completed, API chain is reachable" -ForegroundColor Green
    exit 0
  } else {
    Fail "Unknown decision status: $decision"
  }

} catch {
  Write-Host ""
  Write-Host "[EXCEPTION] $($_.Exception.Message)" -ForegroundColor Red
  if ($_.ErrorDetails -and $_.ErrorDetails.Message) {
    Write-Host "[DETAIL] $($_.ErrorDetails.Message)" -ForegroundColor DarkRed
  }
  exit 1
}