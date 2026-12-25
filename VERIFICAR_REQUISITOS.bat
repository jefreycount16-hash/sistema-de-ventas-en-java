@echo off
chcp 65001 >nul
title Verificar requisitos previos
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0requisitos.ps1" -Accion verificar 
exit /b %errorlevel%
