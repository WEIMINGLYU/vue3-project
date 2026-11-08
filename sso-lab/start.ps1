$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
Set-Location -LiteralPath $root
$ports = 9090,8080,8081,5173,5174
foreach ($port in $ports) {
  $client = [System.Net.Sockets.TcpClient]::new()
  try { if ($client.ConnectAsync('127.0.0.1',$port).Wait(500) -and $client.Connected) { throw "Port $port is in use. Stop the previous lab processes before starting again." } }
  catch [System.AggregateException] { }
  finally { $client.Dispose() }
}
if (!(Test-Path backend\target\tenantflow-backend-0.1.0.jar)) { throw 'Build backend first: npm run backend:build' }
if (!(Test-Path node_modules\keycloak-js)) { throw 'Install dependencies first: npm install --legacy-peer-deps' }
$jdk = Get-ChildItem -LiteralPath "$PSScriptRoot\runtime" -Directory | Where-Object Name -like 'jdk-*' | Select-Object -First 1
$kc = Get-ChildItem -LiteralPath "$PSScriptRoot\runtime" -Directory | Where-Object Name -like 'keycloak-*' | Select-Object -First 1
if (!$jdk -or !$kc) { throw 'Missing local JDK/Keycloak runtime. See sso-lab/README.md.' }
if (!(Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) { throw 'Set JAVA_HOME to a working JDK 17+ for Spring Boot.' }
New-Item -ItemType Directory -Force -Path "$PSScriptRoot\logs","$($kc.FullName)\data\import" | Out-Null
Copy-Item -LiteralPath "$PSScriptRoot\realm-import.json" -Destination "$($kc.FullName)\data\import\sso-learning-realm.json" -Force
$records = @()
$shell = (Get-Process -Id $PID).Path
foreach ($service in 'keycloak','backend-a','backend-b','frontend-a','frontend-b') {
  $arguments = @('-NoProfile','-File',('"'+$PSScriptRoot+'\run-service.ps1"'),'-Service',$service)
  $process = Start-Process -FilePath $shell -ArgumentList $arguments -WorkingDirectory $root -WindowStyle Hidden -PassThru -RedirectStandardOutput "$PSScriptRoot\logs\$service.out.log" -RedirectStandardError "$PSScriptRoot\logs\$service.err.log"
  $records += @{ id=$process.Id; started=$process.StartTime.ToUniversalTime().ToString('o'); service=$service }
  $records | ConvertTo-Json | Set-Content "$PSScriptRoot\pids.json" -Encoding utf8
}
Write-Output 'Starting local SSO lab. Logs: sso-lab/logs. Stop: ./sso-lab/stop.ps1'
foreach ($port in $ports) {
  $ready = $false
  for ($attempt=0; $attempt -lt 90; $attempt++) {
    $client=[System.Net.Sockets.TcpClient]::new()
    try { $ready=$client.ConnectAsync('127.0.0.1',$port).Wait(300) -and $client.Connected } catch { } finally { $client.Dispose() }
    if ($ready) { break }; Start-Sleep -Seconds 1
  }
  if (!$ready) { throw "Service on $port failed to start. Check logs and run stop.ps1 before retrying." }
  Write-Output "Ready: $port"
}
Write-Output 'A: http://127.0.0.1:5173/  B: http://127.0.0.1:5174/  Identity: http://127.0.0.1:9090/'
