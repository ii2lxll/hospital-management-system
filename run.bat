@echo off
rem Windows: compile and start the program
cd /d "%~dp0"
if not exist out mkdir out
javac -encoding UTF-8 -d out src\model\*.java src\service\*.java src\gui\*.java
if errorlevel 1 exit /b 1
java -cp out gui.Main
