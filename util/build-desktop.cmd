@echo off
rem Build the ti5x desktop GUI with the JDK only (javac + jar), no Gradle:
rem desktop\build\javac\ti5x-gui.jar. Windows version of util/build-desktop
rem (always rebuilds). Needs a JDK 17 or later (javac on the PATH or JAVA_HOME).
rem
rem Copyright 2026 Pascal Obry. GPLv3, see COPYING.

setlocal
set ROOT=%~dp0..
set OUT=%ROOT%\desktop\build\javac
set CLASSES=%OUT%\classes
set JBIN=
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" set JBIN=%JAVA_HOME%\bin\

echo Compiling ti5x desktop GUI...
if exist "%CLASSES%" rmdir /s /q "%CLASSES%"
mkdir "%CLASSES%\fonts"
dir /s /b "%ROOT%\engine\src\main\java\*.java" "%ROOT%\face\src\main\java\*.java" "%ROOT%\desktop\src\main\java\*.java" > "%OUT%\sources.txt"
"%JBIN%javac" --release 17 -encoding UTF-8 -d "%CLASSES%" @"%OUT%\sources.txt" || exit /b 1
copy /y "%ROOT%\app\src\main\assets\fonts\*.ttf" "%CLASSES%\fonts\" > nul
copy /y "%ROOT%\app\src\main\res\mipmap-xxxhdpi\ic_launcher.png" "%CLASSES%\icon.png" > nul
if exist "%OUT%\ti5x-gui.jar" del "%OUT%\ti5x-gui.jar"
"%JBIN%jar" --create --file "%OUT%\ti5x-gui.jar" --main-class net.obry.ti5x.desktop.Main -C "%CLASSES%" . || exit /b 1
echo Built %OUT%\ti5x-gui.jar
