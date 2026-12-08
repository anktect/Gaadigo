#!/bin/sh
# Compiles GaadiGo and starts the web app at http://localhost:8080 (or the port you pass).
# Usage: ./run-web.sh        or        ./run-web.sh 8081
set -e
cd "$(dirname "$0")"

# Use the JDK in JAVA_HOME if it is set, so an older Java on the PATH is never picked by mistake.
if [ -n "$JAVA_HOME" ]; then JAVAC="$JAVA_HOME/bin/javac"; JAVA="$JAVA_HOME/bin/java"; else JAVAC="javac"; JAVA="java"; fi

rm -rf out; mkdir -p out
"$JAVAC" --release 17 -Xlint:all -d out $(find src -name "*.java")
"$JAVA" -cp out com.gaadigo.web.WebServer "$@"
