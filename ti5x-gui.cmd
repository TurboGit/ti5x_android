@echo off
rem The ti5x desktop GUI (Windows). Builds it with util\build-desktop.cmd if
rem the jar is missing (delete it to rebuild).
rem
rem Copyright 2026 Pascal Obry. GPLv3, see COPYING.

setlocal
set ROOT=%~dp0
set JAR=%ROOT%desktop\build\javac\ti5x-gui.jar
if not exist "%JAR%" call "%ROOT%util\build-desktop.cmd" || exit /b 1
set JAVAW=javaw
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javaw.exe" set JAVAW=%JAVA_HOME%\bin\javaw
start "" "%JAVAW%" -Xmx64m -XX:+UseSerialGC -jar "%JAR%" %*
