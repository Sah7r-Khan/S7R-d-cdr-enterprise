#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
bash scripts/build.sh
javac -cp build/classes -d build/test tests/java/SmokeTest.java
java -cp build/classes:build/test SmokeTest
python3 -m pytest -q ai-engine/tests
