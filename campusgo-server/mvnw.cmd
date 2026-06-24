@echo off
setlocal

set "BASEDIR=%~dp0"
set "WRAPPER_PROPERTIES=%BASEDIR%.mvn\wrapper\maven-wrapper.properties"
set "MAVEN_VERSION=3.9.9"
set "MAVEN_DIR=apache-maven-%MAVEN_VERSION%"
set "MVNW_CACHE=%USERPROFILE%\.m2\wrapper\dists"
set "MVNW_HOME=%MVNW_CACHE%\%MAVEN_DIR%"

if not exist "%WRAPPER_PROPERTIES%" (
  echo Maven wrapper properties not found: %WRAPPER_PROPERTIES%
  exit /b 1
)

for /f "tokens=1,* delims==" %%A in (%WRAPPER_PROPERTIES%) do (
  if "%%A"=="distributionUrl" set "DISTRIBUTION_URL=%%B"
)

if not defined DISTRIBUTION_URL (
  echo distributionUrl is missing in %WRAPPER_PROPERTIES%
  exit /b 1
)

if not exist "%MVNW_HOME%\bin\mvn.cmd" (
  echo Downloading Maven %MAVEN_VERSION%...
  if not exist "%MVNW_CACHE%" mkdir "%MVNW_CACHE%"
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference = 'Stop'; $url = '%DISTRIBUTION_URL%'; $zip = Join-Path $env:TEMP 'apache-maven-%MAVEN_VERSION%-bin.zip'; Invoke-WebRequest -Uri $url -OutFile $zip; Expand-Archive -Force -Path $zip -DestinationPath '%MVNW_CACHE%'; Remove-Item -Force $zip"
  if errorlevel 1 exit /b 1
)

call "%MVNW_HOME%\bin\mvn.cmd" %*
exit /b %ERRORLEVEL%
