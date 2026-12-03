@echo off
chcp 65001 >nul
title Salinha - controle virtual
cd /d "%~dp0"
where python >nul 2>nul
if errorlevel 1 (
  echo O Python nao esta instalado.
  echo Abra a Microsoft Store, procure "Python 3.12", instale e rode este arquivo de novo.
  pause
  exit /b
)
echo Preparando o controle virtual (so demora na primeira vez)...
echo Se aparecer um instalador do "ViGEmBus", aceite e clique em Next ate o fim.
python -m pip install --quiet --upgrade vgamepad websockets
python controle.py
pause
