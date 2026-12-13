@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0"

echo ============================================================
echo   Клуб настольных игр - запуск демоверсии (база H2)
echo ============================================================
echo.

where java >nul 2>nul
if errorlevel 1 (
    echo [ОШИБКА] Java не найдена. Установите JDK 17 и повторите запуск.
    echo Скачать: https://adoptium.net/
    pause
    exit /b 1
)

set "JAR=target\board-games-club-1.0.0.jar"

if not exist "%JAR%" (
    echo Файл приложения не найден, выполняется сборка. Первый запуск
    echo может занять несколько минут...
    if exist mvnw.cmd (
        call mvnw.cmd -q -DskipTests package
    ) else (
        echo [ОШИБКА] Нет ни собранного JAR, ни Maven Wrapper.
        echo Установите Maven 3.9+ или скачайте готовый JAR.
        pause
        exit /b 1
    )
)

if not exist "%JAR%" (
    echo [ОШИБКА] Сборка не удалась. Смотрите сообщения выше.
    pause
    exit /b 1
)

if /I not "%~1"=="--no-browser" (
    start "" powershell -NoProfile -WindowStyle Hidden -Command "Start-Sleep -Seconds 18; Start-Process 'http://localhost:8080'"
    echo Браузер откроется автоматически через ~18 секунд.
)

echo Адрес приложения: http://localhost:8080
echo Логин администратора: admin / admin123
echo.
echo Чтобы остановить сервер, нажмите Ctrl+C или закройте это окно.
echo ============================================================
echo.

java -jar "%JAR%" --spring.profiles.active=h2

echo.
echo Сервер остановлен.
pause
