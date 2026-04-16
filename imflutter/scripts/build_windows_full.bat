@echo off
setlocal

set "SCRIPT_DIR=%~dp0"
for %%I in ("%SCRIPT_DIR%..") do set "PROJECT_DIR=%%~fI"

if not "%FLUTTER_BIN%"=="" (
  set "FLUTTER_CMD=%FLUTTER_BIN%"
) else if exist "D:\work\env\flutter\bin\flutter.bat" (
  set "FLUTTER_CMD=D:\work\env\flutter\bin\flutter.bat"
) else (
  set "FLUTTER_CMD=flutter"
)

if "%API_BASE_URL%"=="" (
  set /p API_BASE_URL=请输入 API_BASE_URL（示例: https://example.com 或 http://192.168.1.100:8188）:
)
if "%API_BASE_URL%"=="" (
  echo API_BASE_URL 不能为空
  exit /b 1
)

if "%API_PREFIX%"=="" (
  set /p API_PREFIX=请输入 API_PREFIX（示例: /api，直接回车默认 /api）:
)
if "%API_PREFIX%"=="" set "API_PREFIX=/api"

if "%WS_URL%"=="" (
  set /p WS_URL=请输入 WS_URL（示例: wss://example.com/api/ws 或 ws://192.168.1.100:8089/ws）:
)
if "%WS_URL%"=="" (
  echo WS_URL 不能为空
  exit /b 1
)

pushd "%PROJECT_DIR%" || exit /b 1

echo [1/3] flutter clean
call "%FLUTTER_CMD%" clean
if errorlevel 1 goto :fail

echo [2/3] flutter pub get
call "%FLUTTER_CMD%" pub get
if errorlevel 1 goto :fail

echo [3/3] flutter build windows --release
call "%FLUTTER_CMD%" build windows --release ^
  --dart-define=API_BASE_URL=%API_BASE_URL% ^
  --dart-define=API_PREFIX=%API_PREFIX% ^
  --dart-define=WS_URL=%WS_URL%
if errorlevel 1 goto :fail

echo Build finished:
echo %PROJECT_DIR%\build\windows\x64\runner\Release

popd
exit /b 0

:fail
set "EXIT_CODE=%ERRORLEVEL%"
popd
exit /b %EXIT_CODE%
