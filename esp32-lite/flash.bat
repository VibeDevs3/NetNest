@echo off
title NetNest Lite ESP32 Flasher
cd /d "%~dp0"
python flash.py %*
pause
