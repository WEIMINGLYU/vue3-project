$ErrorActionPreference = 'Stop'
$recordPath = Join-Path $PSScriptRoot 'pids.json'
if (!(Test-Path -LiteralPath $recordPath)) { Write-Output 'No managed lab processes recorded.'; return }
$records = Get-Content -LiteralPath $recordPath -Raw | ConvertFrom-Json
foreach ($record in $records) {
  $process = Get-Process -Id $record.id -ErrorAction SilentlyContinue
  if ($process -and $process.StartTime.ToUniversalTime().ToString('o') -eq $record.started) {
    # Kill only the process tree started by start.ps1; verify start time to avoid PID reuse.
    & taskkill.exe /PID $record.id /T /F
  }
}
Remove-Item -LiteralPath $recordPath
