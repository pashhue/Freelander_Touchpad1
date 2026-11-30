@echo off
setlocal
cd /d "%~dp0"

rem Find common ADB locations when adb.exe is not added to PATH.
if not defined ADB if exist "C:\platform-tools\platform-tools\adb.exe" set "ADB=C:\platform-tools\platform-tools\adb.exe"
if not defined ADB if exist "C:\platform-tools\adb.exe" set "ADB=C:\platform-tools\adb.exe"
if not defined ADB if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"

echo ==========================================
echo       FREELANDER TOUCHPAD - WINDOWS
echo ==========================================
python "%~dp0touchpad_pc.py"
set "EXIT_CODE=%ERRORLEVEL%"
if not "%EXIT_CODE%"=="0" (
    echo.
    echo ERROR: Touchpad client stopped with code %EXIT_CODE%.
)
echo.
pause
exit /b %EXIT_CODE%
