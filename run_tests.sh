#!/usr/bin/env bash
set -euo pipefail

python3 -m pytest \
  --cov=log_analyzer \
  --cov-report=term-missing \
  --cov-report=html \
  --html=report.html \
  --self-contained-html

echo "Coverage report: htmlcov/index.html"
echo "Test report:      report.html"
