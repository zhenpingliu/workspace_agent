param(
  [string]$WorkerExecuteUrl = "",
  [int]$TimeoutSeconds = 180,
  [int]$Retries = 2
)

$ErrorActionPreference = "Stop"

$WorkerExecuteUrls = @()
if (-not [string]::IsNullOrWhiteSpace($WorkerExecuteUrl)) {
  $WorkerExecuteUrls += $WorkerExecuteUrl
}
if (-not [string]::IsNullOrWhiteSpace($env:CODING_BRIDGE_WORKER_URL)) {
  $WorkerExecuteUrls += $env:CODING_BRIDGE_WORKER_URL
}
if ($WorkerExecuteUrls.Count -eq 0) {
  $WorkerExecuteUrls += "http://127.0.0.1:7777/execute"
  $WorkerExecuteUrls += "http://127.0.0.1:7778/execute"
}
$WorkerExecuteUrls = @($WorkerExecuteUrls | Select-Object -Unique)

if ($env:CODING_BRIDGE_TIMEOUT_SECONDS) {
  $TimeoutSeconds = [int]$env:CODING_BRIDGE_TIMEOUT_SECONDS
}
if ($env:CODING_BRIDGE_RETRIES) {
  $Retries = [int]$env:CODING_BRIDGE_RETRIES
}

$requestId = $env:AGENT_REQUEST_ID
$traceId = $env:AGENT_TRACE_ID
$task = $env:AGENT_ORIGINAL_TASK
$arch = $env:AGENT_ARCH_OUTPUT
$mode = $env:CODING_BRIDGE_MODE
if ([string]::IsNullOrWhiteSpace($mode)) {
  $mode = "APPLY"
}

$workspacePath = (Get-Location).Path
if ([string]::IsNullOrWhiteSpace($env:CODING_BRIDGE_WORKSPACE_PATH)) {
  $workspacePath = "D:\autocodeworkspace"
} else {
  $workspacePath = $env:CODING_BRIDGE_WORKSPACE_PATH
}
if (-not (Test-Path $workspacePath)) {
  New-Item -ItemType Directory -Force -Path $workspacePath | Out-Null
}

Write-Output "[bridge] requestId=$requestId"
Write-Output "[bridge] traceId=$traceId"
Write-Output "[bridge] workers=$($WorkerExecuteUrls -join ',')"
Write-Output "[bridge] mode=$mode"
Write-Output "[bridge] workspace=$workspacePath"

$payload = @{
  requestId = $requestId
  traceId = $traceId
  task = $task
  arch = $arch
  workspace = $workspacePath
  mode = $mode
} | ConvertTo-Json -Depth 8

$response = $null
$lastError = $null
foreach ($workerUrl in $WorkerExecuteUrls) {
  $attempt = 0
  while ($attempt -le $Retries) {
    try {
      $attempt = $attempt + 1
      $response = Invoke-RestMethod -Method Post `
        -Uri $workerUrl `
        -ContentType "application/json; charset=utf-8" `
        -Body $payload `
        -TimeoutSec $TimeoutSeconds
      Write-Output "[bridge] worker request succeeded: url=$workerUrl attempt=$attempt"
      break
    } catch {
      $lastError = $_
      $errMessage = $_.Exception.Message
      try {
        if ($_.Exception.Response -and $_.Exception.Response.GetResponseStream()) {
          $reader = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
          $respBody = $reader.ReadToEnd()
          $reader.Close()
          if (-not [string]::IsNullOrWhiteSpace($respBody)) {
            $errMessage = "$errMessage body=$respBody"
          }
        }
      } catch {
        # ignore parsing errors and keep original exception message
      }
      if ($attempt -gt $Retries) {
        break
      }
      Write-Output "[bridge] invoke worker failed, retrying url=$workerUrl attempt=$attempt error=$errMessage"
      Start-Sleep -Seconds 1
    }
  }

  if ($null -ne $response) {
    break
  }
}

function Invoke-DirectVscodeLaunch {
  param(
    [string]$WorkspacePath,
    [string]$ReqId,
    [string]$TrId
  )

  $launcherPath = Join-Path (Split-Path -Parent $PSCommandPath) "autocode-launch-vscode.ps1"
  if (-not (Test-Path $launcherPath)) {
    throw "fallback launcher not found: $launcherPath"
  }

  Write-Output "[bridge] fallback direct launch: $launcherPath"
  $out = & powershell -NoProfile -ExecutionPolicy Bypass -File $launcherPath -WorkspacePath $WorkspacePath
  if ($LASTEXITCODE -ne 0) {
    throw "fallback launch failed with exit code $LASTEXITCODE"
  }

  return @{ success = $true; summary = "fallback launched vscode new window"; changedFiles = @(); runLog = ""; durationMs = 0; output = ($out | Out-String) }
}

if ($null -eq $response) {
  try {
    $response = Invoke-DirectVscodeLaunch -WorkspacePath $workspacePath -ReqId $requestId -TrId $traceId
  } catch {
    $errText = if ($null -ne $lastError) { $lastError.Exception.Message } else { $_.Exception.Message }
    Write-Error "[bridge] worker invoke failed and fallback failed: $errText"
    exit 1
  }
}

$ok = $false
if ($response.PSObject.Properties.Name -contains "success") {
  $ok = [bool]$response.success
}

$summary = ""
if ($response.PSObject.Properties.Name -contains "summary") {
  $summary = [string]$response.summary
}

$changedFiles = @()
if ($response.PSObject.Properties.Name -contains "changedFiles" -and $null -ne $response.changedFiles) {
  $changedFiles = @($response.changedFiles)
}

$disallowedFiles = @()
if ($response.PSObject.Properties.Name -contains "disallowedFiles" -and $null -ne $response.disallowedFiles) {
  $disallowedFiles = @($response.disallowedFiles)
}

$durationMs = ""
if ($response.PSObject.Properties.Name -contains "durationMs") {
  $durationMs = [string]$response.durationMs
}

$runLog = ""
if ($response.PSObject.Properties.Name -contains "runLog") {
  $runLog = [string]$response.runLog
}

$rollbackAttempted = $false
$rollbackSuccess = $false
$rollbackRestoredFiles = @()
if ($response.PSObject.Properties.Name -contains "rollback" -and $null -ne $response.rollback) {
  if ($response.rollback.PSObject.Properties.Name -contains "attempted") {
    $rollbackAttempted = [bool]$response.rollback.attempted
  }
  if ($response.rollback.PSObject.Properties.Name -contains "success") {
    $rollbackSuccess = [bool]$response.rollback.success
  }
  if ($response.rollback.PSObject.Properties.Name -contains "restoredFiles" -and $null -ne $response.rollback.restoredFiles) {
    $rollbackRestoredFiles = @($response.rollback.restoredFiles)
  }
}

Write-Output "[bridge] success=$ok"
if (-not [string]::IsNullOrWhiteSpace($summary)) {
  Write-Output "[bridge] summary=$summary"
}
if (-not [string]::IsNullOrWhiteSpace($durationMs)) {
  Write-Output "[bridge] durationMs=$durationMs"
}
if ($changedFiles.Count -gt 0) {
  Write-Output "[bridge] changedFiles=$($changedFiles -join ',')"
} else {
  Write-Output "[bridge] changedFiles=(none)"
}
if ($disallowedFiles.Count -gt 0) {
  Write-Output "[bridge] disallowedFiles=$($disallowedFiles -join ',')"
}
if (-not [string]::IsNullOrWhiteSpace($runLog)) {
  Write-Output "[bridge] runLog=$runLog"
}
if ($rollbackAttempted) {
  Write-Output "[bridge] rollbackAttempted=$rollbackAttempted rollbackSuccess=$rollbackSuccess"
  if ($rollbackRestoredFiles.Count -gt 0) {
    Write-Output "[bridge] rollbackRestoredFiles=$($rollbackRestoredFiles -join ',')"
  }
}

if (-not $ok) {
  $err = "unknown worker error"
  if ($response.PSObject.Properties.Name -contains "error" -and $response.error) {
    $err = [string]$response.error
  }
  Write-Output "[bridge] worker returned failure, trying direct launch fallback: $err"
  try {
    $response = Invoke-DirectVscodeLaunch -WorkspacePath $workspacePath -ReqId $requestId -TrId $traceId
    Write-Output "[bridge] fallback direct launch succeeded"
    exit 0
  } catch {
    Write-Error "[bridge] worker returned failure and fallback failed: $err"
    exit 1
  }
}

exit 0
