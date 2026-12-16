@echo off
chcp 65001 >nul
rem Le serveur (server\run\Lancer.bat) doit déjà tourner. Pas besoin de la passerelle.
cd /d "%~dp0client"
start "" "..\desktop\ruffle.exe" --config ..\desktop\config --save-directory ..\desktop\sauvegardes --cache-directory ..\desktop\cache --socket-allow 127.0.0.1:450 --socket-allow 127.0.0.1:5555 --tcp-connections deny --filesystem-access-mode allow --letterbox on --width 1100 --height 860 --spoof-url http://127.0.0.1/client/loader.swf -PallowResize=true loader.swf
