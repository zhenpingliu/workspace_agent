param(
  [string]$WorkspacePath = "",
  [switch]$Wait,
  [switch]$NoLaunch,
  [switch]$UseUniqueWorkspace = $true,
  [switch]$OpenEmpty
)

$ErrorActionPreference = "Stop"

function Resolve-CodeCommand {
  $cmd = Get-Command code -ErrorAction SilentlyContinue
  if ($null -ne $cmd) {
    return $cmd.Source
  }

  $defaultCmd = Join-Path $env:LOCALAPPDATA "Programs\Microsoft VS Code\bin\code.cmd"
  if (Test-Path $defaultCmd) {
    return $defaultCmd
  }

  $defaultExe = Join-Path $env:LOCALAPPDATA "Programs\Microsoft VS Code\Code.exe"
  if (Test-Path $defaultExe) {
    return $defaultExe
  }

  return ""
}

if ([string]::IsNullOrWhiteSpace($WorkspacePath)) {
  if (-not [string]::IsNullOrWhiteSpace($env:AGENT_WORKSPACE)) {
    $WorkspacePath = $env:AGENT_WORKSPACE
  } else {
    $WorkspacePath = (Get-Location).Path
  }
}

$workspaceFull = [System.IO.Path]::GetFullPath($WorkspacePath)
if (-not (Test-Path $workspaceFull)) {
  Write-Error "workspace path not found: $workspaceFull"
  exit 1
}

$codePath = Resolve-CodeCommand
if ([string]::IsNullOrWhiteSpace($codePath)) {
  Write-Error "VS Code command not found. Please ensure code is installed and command is available."
  exit 1
}

if ($NoLaunch) {
  Write-Output "[autocode-launch] dry-run only"
  Write-Output "[autocode-launch] codePath=$codePath"
  Write-Output "[autocode-launch] workspace=$workspaceFull"
  Write-Output "[autocode-launch] uniqueWorkspace=$UseUniqueWorkspace"
  Write-Output "[autocode-launch] openEmpty=$OpenEmpty"
  exit 0
}

$launchTarget = ""
$args = @("--new-window")
if ($OpenEmpty) {
  $emptyBaseDir = Join-Path $workspaceFull "build/agent-bridge/empty-workspaces"
  New-Item -ItemType Directory -Force -Path $emptyBaseDir | Out-Null
  $emptyStamp = Get-Date -Format "yyyyMMdd-HHmmss-fff"
  $emptyDir = Join-Path $emptyBaseDir "empty-$emptyStamp"
  New-Item -ItemType Directory -Force -Path $emptyDir | Out-Null
  $launchTarget = $emptyDir
  $args += @("$launchTarget")
} else {
  $launchTarget = $workspaceFull
  if ($UseUniqueWorkspace) {
    $workspaceMetaDir = Join-Path $workspaceFull "build/agent-bridge/workspaces"
    New-Item -ItemType Directory -Force -Path $workspaceMetaDir | Out-Null
    $stamp = Get-Date -Format "yyyyMMdd-HHmmss-fff"
    $workspaceFile = Join-Path $workspaceMetaDir "launch-$stamp.code-workspace"

    $workspaceJson = @{
      folders = @(
        @{ path = $workspaceFull }
      )
      settings = @{}
    } | ConvertTo-Json -Depth 5
    $workspaceJson | Set-Content -Path $workspaceFile -Encoding UTF8
    $launchTarget = $workspaceFile
  }
  $args += @("$launchTarget")
}

if ($Wait) {
  $args = @("--wait") + $args
}

$proc = Start-Process -FilePath $codePath -ArgumentList $args -PassThru
Write-Output "[autocode-launch] launched vscode pid=$($proc.Id)"
Write-Output "[autocode-launch] openEmpty=$OpenEmpty"
Write-Output "[autocode-launch] workspace=$workspaceFull"
Write-Output "[autocode-launch] launchTarget=$launchTarget"
exit 0
