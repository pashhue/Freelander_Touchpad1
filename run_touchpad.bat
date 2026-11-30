@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo ==========================================
echo       FREELANDER TOUCHPAD - WINDOWS
echo ==========================================
python touchpad_pc.py
if errorlevel 1 (
    echo.
    echo Не удалось запустить мост мыши.
)
echo.
pause
