@REM Maven Wrapper simplificado do SGTCC (Windows). Uso: mvnw.cmd spring-boot:run
@echo off
setlocal
set "BASEDIR=%~dp0"
set "URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.11/apache-maven-3.9.11-bin.tar.gz"
if exist "%BASEDIR%.mvn\wrapper\maven-wrapper.properties" for /f "tokens=1,* delims==" %%a in ('findstr /b "distributionUrl=" "%BASEDIR%.mvn\wrapper\maven-wrapper.properties"') do set "URL=%%b"
for %%f in ("%URL%") do set "ARQUIVO=%%~nxf"
set "NOME=%ARQUIVO:-bin.tar.gz=%"
set "DESTINO=%USERPROFILE%\.m2\wrapper\dists\%NOME%"
set "MVN=%DESTINO%\%NOME%\bin\mvn.cmd"
if not exist "%MVN%" (
  echo Baixando %NOME% ^(somente na primeira vez^)...
  if not exist "%DESTINO%" mkdir "%DESTINO%"
  powershell -NoProfile -Command "Invoke-WebRequest -Uri '%URL%' -OutFile '%DESTINO%\%ARQUIVO%'" || exit /b 1
  tar -xzf "%DESTINO%\%ARQUIVO%" -C "%DESTINO%" || exit /b 1
  del "%DESTINO%\%ARQUIVO%"
)
call "%MVN%" -f "%BASEDIR%pom.xml" %*
