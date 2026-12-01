#!/bin/bash
# Compila e executa o sistema (Linux/Mac). Rode a partir da pasta raiz do projeto.
set -e
mkdir -p out
javac -encoding UTF-8 -cp "lib/*" -d out $(find src -name "*.java")
java -cp "out:lib/*:." academia.Main
