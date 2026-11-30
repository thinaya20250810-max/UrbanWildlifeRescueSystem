#!/bin/sh
# Compiles the program and the tests, then runs the tests (Mac / Linux).
rm -rf out && mkdir out
javac -d out $(find src test -name "*.java") || exit 1
java -cp out rescue.SystemTests