#!/bin/sh
# Minimal wrapper stub - delegates to gradle if installed, else message
set -e
DIR=$(dirname "$0")
JAR="$DIR/gradle/wrapper/gradle-wrapper.jar"
if [ -f "$JAR" ]; then
  exec java -jar "$JAR" "$@"
else
  echo "Gradle wrapper jar missing. Downloading..."
  mkdir -p "$DIR/gradle/wrapper"
  # fallback: try to find gradle
  if command -v gradle >/dev/null 2>&1; then
    exec gradle "$@"
  else
    echo "Please install Gradle or download gradle-wrapper.jar manually"
    exit 1
  fi
fi
