@echo off
rem Compiles and starts Shelfwise on Windows.
if exist out rmdir /s /q out
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt
del sources.txt
if errorlevel 1 goto :eof
java -cp "out;lib/*" com.library.web.WebApp %*
