@echo off
chcp 65001 >nul
rem Só compila (não executa). Serve para conferir se os arquivos Java estão certos.
rem Rode a partir da pasta raiz do projeto.
if not exist out mkdir out
dir /s /b src\*.java > fontes.txt
javac -encoding UTF-8 -cp "lib\*" -d out @fontes.txt
if errorlevel 1 (
  echo.
  echo ERRO: veja as mensagens acima.
) else (
  echo.
  echo Compilou sem erros.
)
del fontes.txt
pause