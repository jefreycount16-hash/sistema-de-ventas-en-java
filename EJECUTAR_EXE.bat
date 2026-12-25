@echo off
chcp 65001 >nul
title Ejecutar Sistema de Ventas (.exe)
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0requisitos.ps1" -Accion exe-ejecutar 
exit /b %errorlevel%
