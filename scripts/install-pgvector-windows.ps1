# Requires Administrator PowerShell
# Installs community pgvector binaries into PostgreSQL 17 and enables the extension.

$ErrorActionPreference = "Stop"
$pgRoot = "C:\Program Files\PostgreSQL\17"
$src = "$env:TEMP\pgvector-pg17"

if (-not (Test-Path "$src\lib\vector.dll")) {
    $zip = "$env:TEMP\pgvector-pg17.zip"
    Invoke-WebRequest -Uri "https://github.com/andreiramani/pgvector_pgsql_windows/releases/download/0.8.2_17.6/vector.v0.8.2-pg17.zip" -OutFile $zip
    if (Test-Path $src) { Remove-Item $src -Recurse -Force }
    Expand-Archive -Path $zip -DestinationPath $src -Force
}

Copy-Item "$src\lib\vector.dll" "$pgRoot\lib\vector.dll" -Force
New-Item -ItemType Directory -Force -Path "$pgRoot\share\extension" | Out-Null
Copy-Item "$src\share\extension\*" "$pgRoot\share\extension\" -Force

Restart-Service postgresql-x64-17
Start-Sleep -Seconds 3

$env:PGPASSWORD = if ($env:POSTGRES_PASSWORD) { $env:POSTGRES_PASSWORD } else { "postgres" }
& "$pgRoot\bin\psql.exe" -U postgres -h localhost -c "CREATE DATABASE jarvis_vector;" 2>$null
& "$pgRoot\bin\psql.exe" -U postgres -h localhost -d jarvis_vector -c "CREATE EXTENSION IF NOT EXISTS vector;"
& "$pgRoot\bin\psql.exe" -U postgres -h localhost -d jarvis_vector -c "SELECT extname, extversion FROM pg_extension WHERE extname='vector';"

Write-Host "pgvector install complete."
