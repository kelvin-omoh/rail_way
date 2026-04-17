@echo off
cd /d "%~dp0"
:start
"C:\Users\Kelvin\.antigravity\extensions\redhat.java-1.53.0-win32-x64\jre\21.0.10-win32-x86_64\bin\java.exe" -cp "bin;OOPrailwaySim.jar" RailwaySim
if %ERRORLEVEL% EQU 0 goto end
:end
pause
