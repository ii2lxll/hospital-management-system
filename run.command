#!/bin/sh
# macOS / Linux: compile and start the program
set -eu
cd "$(dirname "$0")"
mkdir -p out
javac -encoding UTF-8 -d out src/model/*.java src/service/*.java src/gui/*.java
java -cp out gui.Main
