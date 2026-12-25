@echo off
chcp 65001 >nul
title Sistema de Ventas Java + SQLite
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0requisitos.ps1" -Accion ejecutar 
exit /b %errorlevel%
