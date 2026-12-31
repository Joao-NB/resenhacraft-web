@echo off
cd /d "%~dp0"
where python >nul 2>&1
if errorlevel 1 (
  echo Python nao foi localizado. Use o instalador grafico na pasta publicassets.
  pause
  exit /b 1
)
python "%~dp0scripts\desktop\performance.py"
if errorlevel 1 echo Atualizacao cancelada ou falhou. Leia a mensagem acima.
pause
