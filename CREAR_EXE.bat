@echo off
chcp 65001 >nul
title Crear ejecutable .exe
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0requisitos.ps1" -Accion exe 
exit /b %errorlevel%
