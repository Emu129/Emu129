@echo off
chcp 65001 >nul
cd /d "%~dp0"
title Emulateur Dofus 1.29.1
if not exist "runtime\bin\java.exe" (
  echo Java portable introuvable dans run\runtime.
  pause
  exit /b 1
)
"runtime\bin\java.exe" --enable-native-access=ALL-UNNAMED -jar emu129.jar
pause
