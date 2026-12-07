@echo off
setlocal
set VERSION=9.6.0
set SHA256=bbaeb2fef8710818cf0e261201dab964c572f92b942812df0c3620d62a529a01

where gradle >nul 2>nul
if not errorlevel 1 (
  for /f "tokens=2" %%V in ('gradle --version ^| findstr /C:"Gradle "') do set INSTALLED=%%V
  if "%INSTALLED%"=="%VERSION%" (
    gradle %*
    exit /b %ERRORLEVEL%
  )
)

set BASE=%USERPROFILE%\.gradle\wrapper\dists\luxjson-bootstrap\%VERSION%
set BIN=%BASE%\gradle-%VERSION%\bin\gradle.bat
if not exist "%BIN%" (
  if not exist "%BASE%" mkdir "%BASE%"
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; $zip=Join-Path '%BASE%' 'gradle-%VERSION%-bin.zip'; Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-%VERSION%-bin.zip' -OutFile $zip; $actual=(Get-FileHash -Path $zip -Algorithm SHA256).Hash.ToLowerInvariant(); if ($actual -ne '%SHA256%') { Remove-Item $zip -Force; throw 'Gradle distribution checksum mismatch.' }; Expand-Archive -LiteralPath $zip -DestinationPath '%BASE%' -Force; Remove-Item $zip -Force"
  if errorlevel 1 exit /b 1
)

call "%BIN%" %*
exit /b %ERRORLEVEL%
