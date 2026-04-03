param(
  [int]$Port = 7777,
  [string]$HostAddress = "127.0.0.1",
  [int]$CommandTimeoutSeconds = 300
)

$ErrorActionPreference = "Stop"
$WorkerScriptDir = Split-Path -Parent $PSCommandPath
$WorkerProjectRoot = Split-Path -Parent $WorkerScriptDir
$DefaultWorkspaceRoot = if ([string]::IsNullOrWhiteSpace($env:VSCODE_DEFAULT_WORKSPACE)) { "D:\autocodeworkspace" } else { $env:VSCODE_DEFAULT_WORKSPACE }
if (-not (Test-Path $DefaultWorkspaceRoot)) {
  New-Item -ItemType Directory -Force -Path $DefaultWorkspaceRoot | Out-Null
}

$prefix = "http://$HostAddress`:$Port/"
$listener = New-Object System.Net.HttpListener
$listener.Prefixes.Add($prefix)
$listener.Start()

Write-Output "[worker] listening on $prefix"
Write-Output "[worker] set VSCODE_AUTOCODE_COMMAND to enable real code modification command"
Write-Output "[worker] command timeout seconds=$CommandTimeoutSeconds"
Write-Output "[worker] default workspace=$DefaultWorkspaceRoot"

function Get-ModeValue {
  param($Body)

  $bodyMode = ""
  if ($null -ne $Body -and $Body.PSObject.Properties.Name -contains "mode") {
    $bodyMode = [string]$Body.mode
  }

  if (-not [string]::IsNullOrWhiteSpace($bodyMode)) {
    return $bodyMode.ToUpperInvariant()
  }

  if (-not [string]::IsNullOrWhiteSpace($env:VSCODE_AUTOCODE_MODE)) {
    return $env:VSCODE_AUTOCODE_MODE.ToUpperInvariant()
  }

  return "APPLY"
}

function Get-AllowedPrefixes {
  if ([string]::IsNullOrWhiteSpace($env:VSCODE_ALLOWED_PATH_PREFIXES)) {
    return @()
  }
  $raw = $env:VSCODE_ALLOWED_PATH_PREFIXES.Split(";")
  $items = @()
  foreach ($it in $raw) {
    $normalized = [string]$it
    if ([string]::IsNullOrWhiteSpace($normalized)) {
      continue
    }
    $normalized = $normalized.Replace("\\", "/").Trim().ToLowerInvariant()
    if ($normalized.EndsWith("/")) {
      $normalized = $normalized.Substring(0, $normalized.Length - 1)
    }
    if (-not [string]::IsNullOrWhiteSpace($normalized)) {
      $items += $normalized
    }
  }
  return $items
}

function Is-TrueFlag {
  param([string]$Value)

  if ([string]::IsNullOrWhiteSpace($Value)) {
    return $false
  }
  $normalized = $Value.Trim().ToLowerInvariant()
  return ($normalized -eq "1" -or $normalized -eq "true" -or $normalized -eq "yes" -or $normalized -eq "y")
}

function Test-IsFileAllowed {
  param(
    [string]$File,
    [string[]]$AllowedPrefixes
  )

  if ($AllowedPrefixes.Count -eq 0) {
    return $true
  }

  $normalized = [string]$File
  $normalized = $normalized.Replace("\\", "/").Trim().ToLowerInvariant()

  foreach ($prefix in $AllowedPrefixes) {
    if ($normalized -eq $prefix -or $normalized.StartsWith($prefix + "/")) {
      return $true
    }
  }
  return $false
}

function Write-JsonResponse {
  param(
    [Parameter(Mandatory = $true)]$Context,
    [Parameter(Mandatory = $true)]$Body,
    [int]$StatusCode = 200
  )

  $json = $Body | ConvertTo-Json -Depth 10
  $bytes = [System.Text.Encoding]::UTF8.GetBytes($json)
  $Context.Response.StatusCode = $StatusCode
  $Context.Response.ContentType = "application/json; charset=utf-8"
  $Context.Response.ContentEncoding = [System.Text.Encoding]::UTF8
  $Context.Response.ContentLength64 = $bytes.Length
  $Context.Response.OutputStream.Write($bytes, 0, $bytes.Length)
  $Context.Response.OutputStream.Close()
}

function Get-BodyObject {
  param([Parameter(Mandatory = $true)]$Request)

  $reader = New-Object System.IO.StreamReader($Request.InputStream, [System.Text.Encoding]::UTF8)
  $raw = $reader.ReadToEnd()
  $reader.Close()

  if ([string]::IsNullOrWhiteSpace($raw)) {
    return @{}
  }
  try {
    return ($raw | ConvertFrom-Json)
  } catch {
    $snippet = $raw
    if ($snippet.Length -gt 200) {
      $snippet = $snippet.Substring(0, 200) + "..."
    }
    throw "invalid JSON body: $snippet"
  }
}

function Get-ChangedFiles {
  param([string]$Workspace)

  if (-not (Test-Path (Join-Path $Workspace ".git"))) {
    return @()
  }

  Push-Location $Workspace
  try {
    $oldNativePref = $global:PSNativeCommandUseErrorActionPreference
    $global:PSNativeCommandUseErrorActionPreference = $false
    try {
      $inside = (& git rev-parse --is-inside-work-tree 2>$null | Out-String).Trim()
      if ($LASTEXITCODE -ne 0) {
        return @()
      }
      if ($inside -ne "true") {
        return @()
      }

      $lines = & git status --porcelain 2>$null
      if ($LASTEXITCODE -ne 0 -or $null -eq $lines) {
        return @()
      }
    } finally {
      $global:PSNativeCommandUseErrorActionPreference = $oldNativePref
    }

    $result = @()
    foreach ($line in $lines) {
      if ([string]::IsNullOrWhiteSpace($line)) {
        continue
      }
      if ($line.Length -ge 4) {
        $result += $line.Substring(3)
      }
    }
    return $result
  } finally {
    Pop-Location
  }
}

function Restore-Files {
  param(
    [string]$Workspace,
    [string[]]$Files
  )

  if ($Files.Count -eq 0) {
    return @{
      attempted = $false
      success = $true
      restoredFiles = @()
      error = ""
    }
  }

  if (-not (Test-Path (Join-Path $Workspace ".git"))) {
    return @{
      attempted = $true
      success = $false
      restoredFiles = @()
      error = "workspace is not a git repository"
    }
  }

  Push-Location $Workspace
  try {
    $oldNativePref = $global:PSNativeCommandUseErrorActionPreference
    $global:PSNativeCommandUseErrorActionPreference = $false
    try {
      & git restore -- $Files 2>$null
      if ($LASTEXITCODE -ne 0) {
        return @{
          attempted = $true
          success = $false
          restoredFiles = @()
          error = "git restore failed"
        }
      }
    } finally {
      $global:PSNativeCommandUseErrorActionPreference = $oldNativePref
    }

    return @{
      attempted = $true
      success = $true
      restoredFiles = $Files
      error = ""
    }
  } finally {
    Pop-Location
  }
}

function Invoke-AutocodeCommand {
  param(
    [string]$Workspace,
    [string]$Command,
    [hashtable]$EnvMap
  )

  $commandToRun = $Command
  $filePattern = '-File\s+("[^"]+"|\''[^\'']+\''|[^\s]+)'
  $m = [System.Text.RegularExpressions.Regex]::Match($commandToRun, $filePattern)
  if ($m.Success) {
    $rawToken = $m.Groups[1].Value
    $rawPath = $rawToken.Trim('"').Trim("'")
    if (-not [System.IO.Path]::IsPathRooted($rawPath)) {
      $resolved = [System.IO.Path]::GetFullPath((Join-Path $WorkerProjectRoot $rawPath))
      $replacement = "-File `"$resolved`""
      $commandToRun = $commandToRun.Substring(0, $m.Index) + $replacement + $commandToRun.Substring($m.Index + $m.Length)
    }
  }

  $psi = New-Object System.Diagnostics.ProcessStartInfo
  $psi.FileName = "powershell"
  $psi.Arguments = "-NoProfile -ExecutionPolicy Bypass -Command $commandToRun"
  $psi.WorkingDirectory = $Workspace
  $psi.RedirectStandardOutput = $true
  $psi.RedirectStandardError = $true
  $psi.UseShellExecute = $false
  $psi.CreateNoWindow = $true

  foreach ($entry in $EnvMap.GetEnumerator()) {
    $psi.Environment[[string]$entry.Key] = [string]$entry.Value
  }

  $proc = New-Object System.Diagnostics.Process
  $proc.StartInfo = $psi

  $null = $proc.Start()
  $timeoutMs = [Math]::Max(1, $CommandTimeoutSeconds) * 1000
  $finished = $proc.WaitForExit($timeoutMs)

  if (-not $finished) {
    try {
      $proc.Kill($true)
    } catch {
    }

    $stdoutTimeout = $proc.StandardOutput.ReadToEnd()
    $stderrTimeout = $proc.StandardError.ReadToEnd()
    return @{
      exitCode = -1
      output = ($stdoutTimeout + "`n" + $stderrTimeout)
      timedOut = $true
    }
  }

  $stdout = $proc.StandardOutput.ReadToEnd()
  $stderr = $proc.StandardError.ReadToEnd()
  return @{
    exitCode = $proc.ExitCode
    output = ($stdout + "`n" + $stderr)
    timedOut = $false
    usedCommand = $commandToRun
  }
}

try {
  while ($listener.IsListening) {
    $context = $listener.GetContext()
    $request = $context.Request
    $path = $request.Url.AbsolutePath.ToLowerInvariant()

    try {
      if ($request.HttpMethod -eq "GET" -and $path -eq "/health") {
        Write-JsonResponse -Context $context -Body @{ ok = $true; service = "vscode-coding-worker" }
        continue
      }

      if ($request.HttpMethod -eq "POST" -and $path -eq "/execute") {
        $body = Get-BodyObject -Request $request
        $mode = Get-ModeValue -Body $body

        $requestId = [string]$body.requestId
        $traceId = [string]$body.traceId
        $task = [string]$body.task
        $arch = [string]$body.arch
        $workspace = [string]$body.workspace
        if ([string]::IsNullOrWhiteSpace($workspace)) {
          $workspace = $DefaultWorkspaceRoot
        }
        if (-not (Test-Path $workspace)) {
          New-Item -ItemType Directory -Force -Path $workspace | Out-Null
        }

        if (-not (Test-Path $workspace)) {
          Write-JsonResponse -Context $context -StatusCode 400 -Body @{
            success = $false
            error = "workspace not found: $workspace"
          }
          continue
        }

        if ($mode -ne "APPLY" -and $mode -ne "PLAN") {
          Write-JsonResponse -Context $context -StatusCode 400 -Body @{
            success = $false
            error = "unsupported mode: $mode (allowed: APPLY, PLAN)"
          }
          continue
        }

        if ($mode -eq "PLAN") {
          $planSummary = "plan generated (no file changes applied)"
          $planOutput = "Task:`n$task`n`nArchitecture Input:`n$arch"
          $durationPlan = 0

          $logDirPlan = Join-Path $workspace "build/agent-bridge"
          New-Item -ItemType Directory -Force -Path $logDirPlan | Out-Null
          $safeRequestIdPlan = if ([string]::IsNullOrWhiteSpace($requestId)) { "unknown" } else { $requestId }
          $stampPlan = Get-Date -Format "yyyyMMdd-HHmmss"
          $runLogPlan = Join-Path $logDirPlan "worker-run-$stampPlan-$safeRequestIdPlan.json"
          @{
            requestId = $requestId
            traceId = $traceId
            mode = $mode
            workspace = $workspace
            summary = $planSummary
            output = $planOutput
            changedFiles = @()
            durationMs = $durationPlan
          } | ConvertTo-Json -Depth 10 | Set-Content -Path $runLogPlan -Encoding UTF8

          Write-JsonResponse -Context $context -StatusCode 200 -Body @{
            success = $true
            requestId = $requestId
            traceId = $traceId
            mode = $mode
            commandExitCode = 0
            timedOut = $false
            durationMs = $durationPlan
            summary = $planSummary
            output = $planOutput
            changedFiles = @()
            usedCommand = "(none)"
            runLog = $runLogPlan
          }
          continue
        }

        $command = $env:VSCODE_AUTOCODE_COMMAND
        if ([string]::IsNullOrWhiteSpace($command)) {
          Write-JsonResponse -Context $context -StatusCode 200 -Body @{
            success = $false
            summary = "VSCODE_AUTOCODE_COMMAND is empty"
            error = "set VSCODE_AUTOCODE_COMMAND before running worker"
            changedFiles = @()
          }
          continue
        }

        $before = Get-ChangedFiles -Workspace $workspace

        $envMap = @{
          AGENT_REQUEST_ID = $requestId
          AGENT_TRACE_ID = $traceId
          AGENT_ORIGINAL_TASK = $task
          AGENT_ARCH_OUTPUT = $arch
          AGENT_WORKSPACE = $workspace
        }

        $startedAt = [DateTimeOffset]::UtcNow
        $exec = Invoke-AutocodeCommand -Workspace $workspace -Command $command -EnvMap $envMap
        $endedAt = [DateTimeOffset]::UtcNow
        $after = Get-ChangedFiles -Workspace $workspace

        $newFiles = @()
        if ($after.Count -gt 0) {
          $newFiles = $after | Where-Object { $_ -notin $before }
          if ($newFiles.Count -eq 0) {
            $newFiles = $after
          }
        }

        $allowedPrefixes = Get-AllowedPrefixes
        $disallowedFiles = @()
        if ($newFiles.Count -gt 0 -and $allowedPrefixes.Count -gt 0) {
          $disallowedFiles = @($newFiles | Where-Object { -not (Test-IsFileAllowed -File $_ -AllowedPrefixes $allowedPrefixes) })
        }

        $autoRollbackEnabled = Is-TrueFlag -Value $env:VSCODE_AUTO_ROLLBACK_DISALLOWED
        $rollback = @{
          attempted = $false
          success = $true
          restoredFiles = @()
          error = ""
        }
        if ($disallowedFiles.Count -gt 0 -and $autoRollbackEnabled) {
          $rollback = Restore-Files -Workspace $workspace -Files $disallowedFiles
          $afterRollback = Get-ChangedFiles -Workspace $workspace
          $newFiles = @($afterRollback)
          $disallowedFiles = @()
          if ($newFiles.Count -gt 0 -and $allowedPrefixes.Count -gt 0) {
            $disallowedFiles = @($newFiles | Where-Object { -not (Test-IsFileAllowed -File $_ -AllowedPrefixes $allowedPrefixes) })
          }
        }

        $snippet = [string]$exec.output
        if ($snippet.Length -gt 2500) {
          $snippet = $snippet.Substring(0, 2500) + "..."
        }

        $durationMs = [int]($endedAt - $startedAt).TotalMilliseconds

        $logDir = Join-Path $workspace "build/agent-bridge"
        New-Item -ItemType Directory -Force -Path $logDir | Out-Null
        $safeRequestId = if ([string]::IsNullOrWhiteSpace($requestId)) { "unknown" } else { $requestId }
        $stamp = Get-Date -Format "yyyyMMdd-HHmmss"
        $runLog = Join-Path $logDir "worker-run-$stamp-$safeRequestId.json"
        @{
          requestId = $requestId
          traceId = $traceId
          command = $command
          usedCommand = if ($null -ne $exec.usedCommand) { $exec.usedCommand } else { $command }
          workspace = $workspace
          commandExitCode = $exec.exitCode
          timedOut = [bool]$exec.timedOut
          durationMs = $durationMs
          changedFiles = $newFiles
          disallowedFiles = $disallowedFiles
          allowedPrefixes = $allowedPrefixes
          autoRollbackEnabled = $autoRollbackEnabled
          rollback = $rollback
          output = $snippet
        } | ConvertTo-Json -Depth 10 | Set-Content -Path $runLog -Encoding UTF8

        $rollbackError = ""
        if ([bool]$rollback.attempted -and -not [bool]$rollback.success) {
          $rollbackError = [string]$rollback.error
        }
        $applySuccess = ($exec.exitCode -eq 0 -and -not [bool]$exec.timedOut -and $disallowedFiles.Count -eq 0 -and [string]::IsNullOrWhiteSpace($rollbackError))

        $finalError = $null
        if ($disallowedFiles.Count -gt 0) {
          $finalError = "changed files violate allowed prefixes"
        }
        if (-not [string]::IsNullOrWhiteSpace($rollbackError)) {
          $finalError = "auto rollback failed: $rollbackError"
        }

        Write-JsonResponse -Context $context -StatusCode 200 -Body @{
          success = $applySuccess
          requestId = $requestId
          traceId = $traceId
          mode = $mode
          commandExitCode = $exec.exitCode
          timedOut = [bool]$exec.timedOut
          durationMs = $durationMs
          summary = "autocode command executed"
          output = $snippet
          changedFiles = $newFiles
          disallowedFiles = $disallowedFiles
          allowedPrefixes = $allowedPrefixes
          autoRollbackEnabled = $autoRollbackEnabled
          rollback = $rollback
          usedCommand = if ($null -ne $exec.usedCommand) { $exec.usedCommand } else { $command }
          runLog = $runLog
          error = $finalError
        }
        continue
      }

      Write-JsonResponse -Context $context -StatusCode 404 -Body @{ success = $false; error = "not found" }
    } catch {
      Write-JsonResponse -Context $context -StatusCode 500 -Body @{
        success = $false
        error = $_.Exception.Message
      }
    }
  }
} finally {
  $listener.Stop()
  $listener.Close()
}
