#!/bin/sh
# Compiles and starts Shelfwise on Linux or Mac.
rm -rf out
javac -d out $(find src -name "*.java") || exit 1
java -cp "out:lib/*" com.library.web.WebApp "$@"
