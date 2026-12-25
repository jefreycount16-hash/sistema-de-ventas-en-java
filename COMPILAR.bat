@echo off
chcp 65001 >nul
title Compilar Sistema de Ventas
cd /d "%~dp0"
if "%1"=="/nopause" (
  powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0requisitos.ps1" -Accion compilar -SinPausa
) else (
  powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0requisitos.ps1" -Accion compilar
)
exit /b %errorlevel%
