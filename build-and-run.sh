#!/bin/sh
# Compiles the program and starts it (Mac / Linux). Run from the project folder.
rm -rf out && mkdir out
javac -d out $(find src -name "*.java") || exit 1
java -cp out rescue.Main