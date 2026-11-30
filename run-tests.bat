@echo off
rem Compiles the program and the tests, then runs the tests (Windows).
setlocal enabledelayedexpansion
if exist out rmdir /s /q out
mkdir out
if exist sources.txt del sources.txt
for /r src %%f in (*.java) do (
  set "p=%%f"
  echo "!p:\=/!" >> sources.txt
)
for /r test %%f in (*.java) do (
  set "p=%%f"
  echo "!p:\=/!" >> sources.txt
)
javac -d out @sources.txt
if errorlevel 1 exit /b 1
java -cp out rescue.SystemTests