@echo off
rem Compiles the program and starts it (Windows). Run from the project folder.
setlocal enabledelayedexpansion
if exist out rmdir /s /q out
mkdir out
if exist sources.txt del sources.txt
for /r src %%f in (*.java) do (
  set "p=%%f"
  echo "!p:\=/!" >> sources.txt
)
javac -d out @sources.txt
if errorlevel 1 exit /b 1
java -cp out rescue.Main