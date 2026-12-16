@echo off
setlocal enabledelayedexpansion

echo ==========================================================
echo          MindBridge AI Backend and USB Connection Setup
echo ==========================================================
echo.

:: 1. Check Apache Port 80
echo [1/4] Checking XAMPP Apache Web Server (Port 80)...
netstat -ano | findstr /R /C:":80 .*LISTENING" >nul
if %ERRORLEVEL% EQU 0 (
    echo [OK] Apache is running on port 80.
) else (
    echo [WARN] Apache is NOT running on port 80!
    if exist "C:\xampp\apache_start.bat" (
        echo Starting Apache via XAMPP...
        start "" "C:\xampp\apache_start.bat"
        timeout /t 3 /nobreak >nul
    ) else (
        echo Please start Apache from XAMPP Control Panel.
    )
)
echo.

:: 2. Check MySQL Port 3306
echo [2/4] Checking XAMPP MySQL Database (Port 3306)...
netstat -ano | findstr /R /C:":3306 .*LISTENING" >nul
if %ERRORLEVEL% EQU 0 (
    echo [OK] MySQL is running on port 3306.
) else (
    echo [WARN] MySQL is NOT running on port 3306!
    if exist "C:\xampp\mysql_start.bat" (
        echo Starting MySQL via XAMPP...
        start "" "C:\xampp\mysql_start.bat"
        timeout /t 3 /nobreak >nul
    ) else (
        echo Please start MySQL from XAMPP Control Panel.
    )
)
echo.

:: 3. Locate ADB
echo [3/4] Locating Android Debug Bridge (ADB)...
set ADB_BIN=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe
if not exist "%ADB_BIN%" (
    where adb >nul 2>&1
    if %ERRORLEVEL% EQU 0 (
        set ADB_BIN=adb
    ) else (
        echo [ERROR] adb.exe not found! Please ensure Android SDK platform-tools is installed.
        pause
        exit /b 1
    )
)
echo [OK] Found ADB: %ADB_BIN%
echo.

:: 4. Check Device and Forward Port 80
echo [4/4] Checking connected Android devices...
"%ADB_BIN%" devices
echo.

echo Forwarding device port 80 to PC Apache for all connected devices...
for /f "tokens=1" %%d in ('"%ADB_BIN%" devices ^| findstr /r /c:"	device"') do (
    echo Forwarding port 80 on %%d (adb -s %%d reverse tcp:80 tcp:80)...
    "%ADB_BIN%" -s %%d reverse tcp:80 tcp:80
)
echo Current reverse mappings:
for /f "tokens=1" %%d in ('"%ADB_BIN%" devices ^| findstr /r /c:"	device"') do (
    echo [%%d]
    "%ADB_BIN%" -s %%d reverse --list
)
echo.

:: 5. Check Scheduled Reminders Task in Windows Task Scheduler
echo [5/5] Checking Windows Task Scheduler for Scheduled Reminders...
schtasks /query /tn "MindBridge_Scheduled_Reminders" >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    echo [OK] MindBridge_Scheduled_Reminders task is registered.
) else (
    echo [INFO] Registering MindBridge_Scheduled_Reminders task (every 15 min)...
    schtasks /create /tn "MindBridge_Scheduled_Reminders" /tr "C:\xampp\php\php.exe -f C:\xampp\htdocs\MindBridge_backend\cron\process_scheduled_reminders.php" /sc minute /mo 15 /f >nul 2>&1
    if %ERRORLEVEL% EQU 0 (
        echo [OK] Successfully registered MindBridge_Scheduled_Reminders task.
    ) else (
        echo [WARN] Could not register scheduled task automatically.
    )
)
echo.

echo ==========================================================
echo [SUCCESS] Backend, Notifications and USB Reverse Bridge are active!
echo Starting background USB watcher to keep port 80 forwarded...
echo (Keeps port forwarding alive even if you unplug and replug USB)
echo ==========================================================
echo.

start "MindBridge USB Reverse Watcher" /min powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0adb_watch_reverse.ps1"


echo Done. You may now open MindBridge AI on your phone or emulator.
ping 127.0.0.1 -n 4 >nul
