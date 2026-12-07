@echo off
rem ==========================================================================
rem  Compila, testa e empacota o ETS2 FH6 com Java embutido.
rem  Requer JDK 21 (com jpackage) no PATH ou em JAVA_HOME.
rem  Resultado: dist\ETS2-FH6\ETS2-FH6.exe
rem ==========================================================================
setlocal
cd /d "%~dp0"

set JPACKAGE=jpackage
if defined JAVA_HOME set JPACKAGE="%JAVA_HOME%\bin\jpackage.exe"

set MVN=mvn
if exist "%~dp0mvnw.cmd" set MVN=call "%~dp0mvnw.cmd"

echo [1/4] Compilando e testando...
%MVN% -q clean package
if errorlevel 1 goto erro

echo [2/4] Preparando...
if exist dist\ETS2-FH6 rmdir /s /q dist\ETS2-FH6
if exist target\jpkg rmdir /s /q target\jpkg
mkdir target\jpkg
copy /y target\ets2-fh6.jar target\jpkg\ >nul

echo [3/4] Gerando executavel com Java embutido (jpackage)...
%JPACKAGE% --type app-image --name ETS2-FH6 --app-version 5.0.0 ^
  --vendor "ETS2 FH6" --description "ETS2/ATS Telemetry + botoes do painel" ^
  --input target\jpkg --main-jar ets2-fh6.jar --main-class ets2fh6.App ^
  --icon packaging\app.ico --dest dist ^
  --java-options "-Dfile.encoding=UTF-8" --java-options "-Dsun.stdout.encoding=UTF-8"
if errorlevel 1 goto erro

echo [4/4] Copiando painel, configuracoes e plugin...
if exist html (xcopy /e /i /y /q html dist\ETS2-FH6\html >nul) else (echo AVISO: pasta html nao encontrada, o executavel ficara sem o painel.)
xcopy /e /i /y /q config dist\ETS2-FH6\config >nul
if exist dist\ETS2-FH6\config\settings.json del dist\ETS2-FH6\config\settings.json
xcopy /e /i /y /q plugins dist\ETS2-FH6\plugins >nul
copy /y Ets2TestTelemetry.json dist\ETS2-FH6\ >nul
copy /y README.md dist\ETS2-FH6\ >nul
copy /y LICENSE dist\ETS2-FH6\ >nul

echo.
echo Pronto: dist\ETS2-FH6\ETS2-FH6.exe
exit /b 0

:erro
echo.
echo Falha no build.
exit /b 1
