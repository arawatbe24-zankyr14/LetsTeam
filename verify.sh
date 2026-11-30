#!/usr/bin/env bash
# ---------------------------------------------------------------------
# LetsTeam - standard project check.
#
# Compiles the sources, runs the JUnit tests (which need the database
# configured in src/main/resources/db.properties) and builds the WAR.
#
#   bash verify.sh
#
# Exits with a non-zero status if the build or any test fails.
# ---------------------------------------------------------------------
set -euo pipefail

cd "$(dirname "$0")"

echo "==> Maven build + tests"
mvn -B clean package

echo
echo "==> Build artifact"
ls -lh target/LetsTeam.war
echo "verify.sh: OK"
