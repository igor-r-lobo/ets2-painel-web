@echo off
rem Gera src\main\resources\telemetry-layout.json a partir da definicao da struct do plugin.
rem Usa o compilador C# que ja vem no Windows (.NET Framework 4).
cd /d "%~dp0"
"%WINDIR%\Microsoft.NET\Framework64\v4.0.30319\csc.exe" /nologo /platform:x64 /r:System.Drawing.dll /out:LayoutGen.exe LayoutGen.cs Ets2TelemetryStructure.cs
if errorlevel 1 goto erro
.\LayoutGen.exe ..\..\src\main\resources\telemetry-layout.json
if errorlevel 1 goto erro
del LayoutGen.exe
exit /b 0
:erro
echo Falha ao gerar o layout.
exit /b 1
