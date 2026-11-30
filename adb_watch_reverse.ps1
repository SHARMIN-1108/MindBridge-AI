# MindBridge ADB Reverse Port Watcher
# Automatically detects USB reconnection or phone restart and restores adb reverse tcp:80 tcp:80

$adbPath = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
if (-not (Test-Path $adbPath)) {
    $adbCmd = Get-Command adb -ErrorAction SilentlyContinue
    if ($adbCmd) {
        $adbPath = $adbCmd.Source
    } else {
        Write-Host "[ERROR] adb.exe not found. Please install Android SDK platform-tools." -ForegroundColor Red
        exit 1
    }
}

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "MindBridge USB Reverse Port Watcher Started" -ForegroundColor Green
Write-Host "Monitoring USB device connection and port forwarding (80)..." -ForegroundColor Yellow
Write-Host "==========================================================" -ForegroundColor Cyan

$lastState = ""

while ($true) {
    try {
        $devicesOutput = & $adbPath devices
        $lines = $devicesOutput -split "`r?`n" | Where-Object { $_ -match "\tdevice$" }
        
        if ($lines.Count -gt 0) {
            foreach ($line in $lines) {
                $deviceId = ($line -split "\t")[0].Trim()
                if ($deviceId) {
                    $reverseList = & $adbPath -s $deviceId reverse --list 2>$null
                    $hasReverse = ($reverseList -match "tcp:80 tcp:80")
                    
                    if (-not $hasReverse) {
                        Write-Host "[$(Get-Date -Format 'HH:mm:ss')] Device detected: $deviceId. Restoring adb reverse tcp:80 tcp:80..." -ForegroundColor Green
                        & $adbPath -s $deviceId reverse tcp:80 tcp:80
                        Write-Host "[$(Get-Date -Format 'HH:mm:ss')] Reverse forwarding active for $deviceId (tcp:80 -> localhost:80)." -ForegroundColor Cyan
                    }
                }
            }
        }
    } catch {
        # Keep monitoring even if ADB briefly disconnects
    }
    Start-Sleep -Seconds 3
}

