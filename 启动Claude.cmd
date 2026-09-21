@echo off
chcp 65001 >nul
cd /d "%~dp0"

set CLAUDE_CMD=C:\Users\Elwood\AppData\Roaming\npm\claude.cmd

if exist "%CLAUDE_CMD%" (
    "%CLAUDE_CMD%"
) else (
    claude
)

pause
