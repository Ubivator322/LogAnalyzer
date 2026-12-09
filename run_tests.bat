@echo off
setlocal EnableExtensions
cd /d "%~dp0"

rem JAVA_HOME от JRE не подходит: в нём нет javac.
if defined JAVA_HOME (
  if not exist "%JAVA_HOME%\bin\javac.exe" set "JAVA_HOME="
)

if not defined JAVA_HOME (
  for /d %%D in ("%USERPROFILE%\.jdks\*") do (
    if exist "%%D\bin\javac.exe" set "JAVA_HOME=%%D"
  )
)

if not defined JAVA_HOME (
  for /d %%D in ("C:\Program Files\Java\jdk*" "C:\Program Files\Eclipse Adoptium\jdk*" "C:\Program Files\Amazon Corretto\jdk*") do (
    if exist "%%D\bin\javac.exe" set "JAVA_HOME=%%D"
  )
)

if not defined JAVA_HOME (
  echo Ошибка: не найден JDK 17+. Установи JDK или задай JAVA_HOME.
  exit /b 1
)

if exist mvnw.cmd (
  call mvnw.cmd verify
) else (
  call mvn verify
)
if errorlevel 1 exit /b 1

echo.
echo Coverage report: target\site\jacoco\index.html
echo Test report:     target\reports\surefire.html
