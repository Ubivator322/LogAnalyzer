@echo off
setlocal

python -m pytest --cov=log_analyzer --cov-report=term-missing --cov-report=html --html=report.html --self-contained-html
if errorlevel 1 exit /b 1

echo.
echo Coverage report: htmlcov\index.html
echo Test report:      report.html
