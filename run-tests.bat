@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0"

echo ============================================================
echo   Запуск автоматических тестов проекта
echo ============================================================
echo.

call mvnw.cmd -B test

echo.
echo Отчёт о тестах: target\surefire-reports\
echo Чтобы закрыть окно, нажмите любую клавишу.
pause
