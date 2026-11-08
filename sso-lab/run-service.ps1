param([ValidateSet('keycloak','backend-a','backend-b','frontend-a','frontend-b')][string]$Service)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
Set-Location -LiteralPath $root
switch ($Service) {
  'keycloak' {
    $env:JAVA_HOME = (Get-ChildItem -LiteralPath "$PSScriptRoot\runtime" -Directory | Where-Object Name -like 'jdk-*' | Select-Object -First 1).FullName
    $kc = (Get-ChildItem -LiteralPath "$PSScriptRoot\runtime" -Directory | Where-Object Name -like 'keycloak-*' | Select-Object -First 1).FullName
    Copy-Item -LiteralPath "$PSScriptRoot\themes\tenantflow" -Destination "$kc\themes" -Recurse -Force
    & "$kc\bin\kc.bat" start-dev --http-host=127.0.0.1 --http-port=9090 --import-realm --spi-theme--default=tenantflow --spi-theme--cache-themes=false --spi-theme--cache-templates=false
  }
  { $_ -in 'backend-a','backend-b' } {
    $app = if ($Service -eq 'backend-a') { 'a' } else { 'b' }
    $port = if ($app -eq 'a') { 8080 } else { 8081 }
    $java = Join-Path $env:JAVA_HOME 'bin\java.exe'
    $env:TENANTFLOW_USERS_ENABLED = if ($app -eq 'a') { 'true' } else { 'false' }
    $env:TENANTFLOW_SSO_PROVISION_B = if ($app -eq 'b') { 'true' } else { 'false' }
    $env:SPRING_CONFIG_IMPORT = 'optional:file:./sso-lab/runtime/user-management.properties'
    & $java -jar backend\target\tenantflow-backend-0.1.0.jar --spring.profiles.active=sso --server.address=127.0.0.1 "--server.port=$port" "--tenantflow.sso.client=tenantflow-$app" "--tenantflow.sso.audience=api-$app" "--spring.datasource.url=jdbc:h2:file:./backend/data/sso-$app;MODE=MySQL;DB_CLOSE_ON_EXIT=FALSE"
  }
  'frontend-a' { & node node_modules\vite\bin\vite.js --mode sso --host 127.0.0.1 --port 5173 --strictPort }
  'frontend-b' { & node node_modules\vite\bin\vite.js sso-lab/app-b --host 127.0.0.1 --port 5174 --strictPort }
}
exit $LASTEXITCODE
