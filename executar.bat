@echo off
chcp 65001 >nul
rem Compila e executa o sistema (Windows). Rode a partir da pasta raiz do projeto.
if not exist out mkdir out
dir /s /b src\*.java > fontes.txt
javac -encoding UTF-8 -cp "lib\*" -d out @fontes.txt
if errorlevel 1 (
  del fontes.txt
  pause
  exit /b 1
)
del fontes.txt
java -Dfile.encoding=UTF-8 -cp "out;lib\*;." academia.Main
pause
