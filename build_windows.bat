@echo off
echo ==================================================================
echo   Building Hie Hie no Mi (Stylized VFX Pilot) Forge 1.20.1
echo ==================================================================
where java >nul 2>nul
if %errorlevel% neq 0 (
    echo [ERROR] Chua cai Java 17! Hay cai Eclipse Temurin JDK 17.
    pause
    exit /b 1
)
where gradle >nul 2>nul
if %errorlevel% equ 0 (
    gradle clean build --no-daemon
) else if exist gradlew.bat (
    call gradlew.bat clean build --no-daemon
) else (
    echo [INFO] Cai Gradle 8.8 hoac day len GitHub de GitHub Actions tu dong build file .jar!
    pause
    exit /b 1
)
echo [DONE] File .jar nam tai: build\libs\
pause
