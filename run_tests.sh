#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

if [ -f ./mvnw ]; then
  bash ./mvnw verify
else
  mvn verify
fi

echo "Coverage report: target/site/jacoco/index.html"
echo "Test report:     target/reports/surefire.html"
