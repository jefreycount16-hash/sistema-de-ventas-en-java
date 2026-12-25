@echo off
chcp 65001 >nul
title Sistema de Ventas - Menu principal
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0requisitos.ps1" -Accion menu 
exit /b %errorlevel%
