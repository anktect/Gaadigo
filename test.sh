#!/bin/bash
# Compiles everything and runs SelfCheck with assertions enabled (-ea).
# Usage: bash test.sh
set -e

# Use the JDK in JAVA_HOME if it is set, so an older Java on the PATH is never picked by mistake.
if [ -n "$JAVA_HOME" ]; then
    JAVAC="$JAVA_HOME/bin/javac"
    JAVA="$JAVA_HOME/bin/java"
else
    JAVAC="javac"
    JAVA="java"
fi

rm -rf out
mkdir -p out
"$JAVAC" --release 17 -Xlint:all -d out $(find src -name "*.java")
"$JAVA" -ea -cp out com.gaadigo.SelfCheck
