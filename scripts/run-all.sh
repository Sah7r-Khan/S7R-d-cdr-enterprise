#!/usr/bin/env bash
# Starts ingestion (8081), analytics (8082) and geo (8083). Ctrl+C stops all.
set -euo pipefail
cd "$(dirname "$0")/.."
[ -d build/classes ] || bash scripts/build.sh
trap 'kill 0' EXIT
java -cp build/classes com.cdr.ingestion.IngestionApp &
java -cp build/classes com.cdr.analytics.AnalyticsApp &
java -cp build/classes com.cdr.geo.GeoApp &
wait
