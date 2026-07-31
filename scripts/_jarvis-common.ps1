# Shared helpers for JARVIS start/stop scripts.

$ErrorActionPreference = "Continue"

function Get-JarvisRoot {
    param([string]$ScriptDir)
    if (-not $ScriptDir) { $ScriptDir = $PSScriptRoot }
    if ((Split-Path -Leaf $ScriptDir) -eq "scripts") {
        return (Resolve-Path (Join-Path $ScriptDir "..")).Path
    }
    return (Resolve-Path $ScriptDir).Path
}

function Initialize-JarvisEnv {
    param([string]$Root)

    # Prefer JDK 21 even if JAVA_HOME already points at an older JDK (common on Windows)
    $jdk21 = Get-ChildItem "C:\Program Files\Eclipse Adoptium\jdk-21*" -Directory -ErrorAction SilentlyContinue |
        Sort-Object Name -Descending |
        Select-Object -First 1
    if (-not $jdk21) {
        $jdk21 = Get-ChildItem "C:\Program Files\Java\jdk-21*" -Directory -ErrorAction SilentlyContinue |
            Sort-Object Name -Descending |
            Select-Object -First 1
    }
    if ($jdk21) {
        $env:JAVA_HOME = $jdk21.FullName
    } elseif (-not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\bin\java.exe")) {
        Write-Host "WARNING: Could not auto-detect JDK 21." -ForegroundColor Yellow
    }
    if ($env:JAVA_HOME) {
        $env:Path = "$env:JAVA_HOME\bin;" + $env:Path
    }

    if (-not $env:POSTGRES_PASSWORD) { $env:POSTGRES_PASSWORD = "postgres" }
    if (-not $env:MYSQL_PASSWORD) { $env:MYSQL_PASSWORD = "root" }

    $dirs = @(
        (Join-Path $Root "data\tmp\uploads"),
        (Join-Path $Root "data\vision"),
        (Join-Path $Root "data\images"),
        (Join-Path $Root "data\knowledge")
    )
    foreach ($d in $dirs) {
        New-Item -ItemType Directory -Force -Path $d | Out-Null
    }

    $ollamaBin = "D:\ProgramsOrToolsMemory\Ollama"
    if (Test-Path "$ollamaBin\ollama.exe") {
        $env:Path = "$ollamaBin;" + $env:Path
    }
}

function Test-PortListening {
    param([int]$Port)
    try {
        $c = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue |
            Select-Object -First 1
        return $null -ne $c
    } catch {
        try {
            $tcp = New-Object System.Net.Sockets.TcpClient
            $iar = $tcp.BeginConnect("127.0.0.1", $Port, $null, $null)
            $ok = $iar.AsyncWaitHandle.WaitOne(400)
            if ($ok -and $tcp.Connected) {
                $tcp.EndConnect($iar)
                $tcp.Close()
                return $true
            }
            $tcp.Close()
            return $false
        } catch {
            return $false
        }
    }
}

function Write-JarvisHealth {
    Write-Host ""
    Write-Host "=== JARVIS dependency check ===" -ForegroundColor Cyan

    $checks = @(
        @{ Name = "Ollama"; Port = 11434; Hint = "Run start-ollama.cmd" },
        @{ Name = "MySQL"; Port = 3306; Hint = "Start MySQL service" },
        @{ Name = "PostgreSQL"; Port = 5432; Hint = "Start Postgres service" },
        @{ Name = "Backend"; Port = 8080; Hint = "Run start-backend.cmd" },
        @{ Name = "Frontend"; Port = 5173; Hint = "Run start-frontend.cmd" },
        @{ Name = "ComfyUI"; Port = 8188; Hint = "Optional: scripts\start-comfyui.ps1" }
    )

    foreach ($c in $checks) {
        $ok = Test-PortListening -Port $c.Port
        if ($ok) {
            Write-Host ("  [OK]   {0} :{1}" -f $c.Name, $c.Port) -ForegroundColor Green
        } else {
            Write-Host ("  [--]   {0} :{1}  - {2}" -f $c.Name, $c.Port, $c.Hint) -ForegroundColor Yellow
        }
    }
    Write-Host ""
}

function Stop-PortProcess {
    param([int]$Port, [string]$Label)
    try {
        $pids = @(Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue |
            Select-Object -ExpandProperty OwningProcess -Unique)
        foreach ($procId in $pids) {
            if ($procId -and $procId -gt 0) {
                Write-Host "Stopping $Label (PID $procId) on port $Port ..."
                Stop-Process -Id $procId -Force -ErrorAction SilentlyContinue
            }
        }
    } catch {
        Write-Host "Could not stop port $Port : $_" -ForegroundColor Yellow
    }
}

function Start-JarvisBackendWindow {
    param([string]$Root)

    if (Test-PortListening -Port 8080) {
        Write-Host "Backend already running on http://localhost:8080" -ForegroundColor Green
        return
    }

    if (-not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\bin\java.exe")) {
        Write-Host "ERROR: Java 21 not found. Install Eclipse Temurin JDK 21." -ForegroundColor Red
        return
    }

    $verLine = & "$env:JAVA_HOME\bin\java.exe" -version 2>&1 | Select-Object -First 1 | Out-String
    if ($verLine -notmatch '"21\.') {
        Write-Host "ERROR: JAVA_HOME must be JDK 21. Found: $verLine" -ForegroundColor Red
        Write-Host "JAVA_HOME=$env:JAVA_HOME" -ForegroundColor Red
        return
    }

    $backend = Join-Path $Root "backend"
    $javaHome = $env:JAVA_HOME
    $pg = $env:POSTGRES_PASSWORD
    $my = $env:MYSQL_PASSWORD

    $launcher = Join-Path $Root "data\tmp\run-backend.ps1"
    $launcherBody = @"
`$ErrorActionPreference = 'Continue'
`$env:JAVA_HOME = '$javaHome'
`$env:POSTGRES_PASSWORD = '$pg'
`$env:MYSQL_PASSWORD = '$my'
`$env:Path = `"`$env:JAVA_HOME\bin;`" + `$env:Path
Set-Location '$backend'
Write-Host 'JAVA_HOME=' `$env:JAVA_HOME -ForegroundColor DarkGray
& `"`$env:JAVA_HOME\bin\java.exe`" -version
Write-Host 'JARVIS backend starting (first run may download deps)...' -ForegroundColor Cyan
.\mvnw.cmd spring-boot:run
Write-Host ''
Write-Host 'Backend exited. Press any key to close.' -ForegroundColor Yellow
`$null = `$Host.UI.RawUI.ReadKey('NoEcho,IncludeKeyDown')
"@
    $bom = New-Object System.Text.UTF8Encoding $true
    [System.IO.File]::WriteAllText($launcher, $launcherBody, $bom)

    Write-Host "Starting backend (new window) -> http://localhost:8080" -ForegroundColor Cyan
    Start-Process powershell -ArgumentList @(
        "-NoExit",
        "-ExecutionPolicy", "Bypass",
        "-File", $launcher
    )
}

function Start-JarvisFrontendWindow {
    param([string]$Root)

    if (Test-PortListening -Port 5173) {
        Write-Host "Frontend already running on http://localhost:5173" -ForegroundColor Green
        return
    }

    $frontend = Join-Path $Root "frontend"
    if (-not (Test-Path (Join-Path $frontend "node_modules"))) {
        Write-Host "node_modules missing - running npm install first..." -ForegroundColor Yellow
        Push-Location $frontend
        try { npm install } finally { Pop-Location }
    }

    $launcher = Join-Path $Root "data\tmp\run-frontend.ps1"
    $launcherBody = @"
Set-Location '$frontend'
`$ips = @(Get-NetIPAddress -AddressFamily IPv4 -ErrorAction SilentlyContinue |
  Where-Object { `$_.IPAddress -notlike '127.*' -and `$_.PrefixOrigin -ne 'WellKnown' } |
  Select-Object -ExpandProperty IPAddress -Unique)
Write-Host 'JARVIS frontend starting (LAN enabled)...' -ForegroundColor Cyan
Write-Host '  PC:    http://localhost:5173' -ForegroundColor Green
foreach (`$ip in `$ips) {
  Write-Host ("  Phone: http://{0}:5173  (same Wi-Fi)" -f `$ip) -ForegroundColor Green
}
Write-Host 'Backend must be reachable on the same host at port 8080.' -ForegroundColor DarkGray
npm run dev
Write-Host ''
Write-Host 'Frontend exited. Press any key to close.' -ForegroundColor Yellow
`$null = `$Host.UI.RawUI.ReadKey('NoEcho,IncludeKeyDown')
"@
    $bom = New-Object System.Text.UTF8Encoding $true
    [System.IO.File]::WriteAllText($launcher, $launcherBody, $bom)

    Write-Host "Starting frontend (new window) -> http://localhost:5173 (also LAN)" -ForegroundColor Cyan
    # Best-effort firewall rules so phones can connect (needs Admin; ignore failures)
    try {
        netsh advfirewall firewall add rule name="JARVIS Vite 5173" dir=in action=allow protocol=TCP localport=5173 | Out-Null
        netsh advfirewall firewall add rule name="JARVIS API 8080" dir=in action=allow protocol=TCP localport=8080 | Out-Null
    } catch {}
    Start-Process powershell -ArgumentList @(
        "-NoExit",
        "-ExecutionPolicy", "Bypass",
        "-File", $launcher
    )
}
