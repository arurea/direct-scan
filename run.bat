@echo off
set CP=lib\jfreechart-1.0.19.jar;lib\jcommon-1.0.23.jar

if exist bin rmdir /s /q bin
mkdir bin

dir /s /b src\*.java > sources.txt
javac --release 11 -cp %CP% -d bin @sources.txt
if errorlevel 1 (
    echo Kompilasi gagal.
    pause
    exit /b 1
)
del sources.txt

java -cp bin;%CP% src.app.Main