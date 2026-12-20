#!/usr/bin/env bash
# Compiles every service with the JDK only (Java 17+). Output: build/classes
set -euo pipefail
cd "$(dirname "$0")/.."
rm -rf build && mkdir -p build/classes
javac -d build/classes $(find shared services -name '*.java')
echo "built -> build/classes"
