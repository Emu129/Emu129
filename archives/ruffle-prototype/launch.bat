@echo off
chcp 65001 >nul
cd /d "%~dp0"
title Passerelle Dofus navigateur
rem Le serveur (server\run\Lancer.bat) doit déjà tourner.
start "" http://127.0.0.1:8000/
"..\server\run\runtime\bin\java.exe" -cp outils\classes Passerelle . 8000 false
pause
