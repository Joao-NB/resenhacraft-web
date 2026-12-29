@echo off
cd /d "%~dp0"
echo RES3NHACRAFT - Preparar modpack
echo O instalador baixa arquivos oficiais e prepara uma pasta separada.
echo Feche o Minecraft antes de copiar a pasta final.
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Preparar-Modpack.ps1"
if errorlevel 1 echo Preparacao incompleta. Consulte a mensagem acima.
pause
