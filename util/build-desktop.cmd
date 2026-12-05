@echo off
rem Build the ti5x desktop GUI with the JDK only (javac + jar), no Gradle:
rem desktop\build\javac\ti5x-gui.jar, with the built-in modules made by
rem util\make-resources. Windows version of util/build-desktop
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
mkdir "%CLASSES%\icons"
for %%i in (ic_arrow_up ic_delete ic_tearoff ic_arrow_down) do copy /y "%ROOT%\app\src\main\res\drawable\%%i.xml" "%CLASSES%\icons\" > nul
mkdir "%CLASSES%\help"
copy /y "%ROOT%\app\src\main\assets\help\*.html" "%CLASSES%\help\" > nul
mkdir "%CLASSES%\sounds"
copy /y "%ROOT%\app\src\main\res\raw\button_down.wav" "%CLASSES%\sounds\" > nul
xcopy /e /i /q /y "%ROOT%\face\src\main\resources" "%CLASSES%" > nul

rem the built-in modules and programs (needs Python and GhostScript)
python "%ROOT%\util\make-resources" -q "%OUT%\raw" > "%OUT%\make-resources.log" 2>&1
if errorlevel 1 (
  echo warning: the built-in modules could not be made, see %OUT%\make-resources.log
) else (
  mkdir "%CLASSES%\raw"
  copy /y "%OUT%\raw\*.ti5l" "%CLASSES%\raw\" > nul
  copy /y "%OUT%\raw\*.ti5p" "%CLASSES%\raw\" > nul
)

rem the version, from versionName "x.y" in app\build.gradle
for /f "tokens=2" %%v in ('findstr /c:"versionName" "%ROOT%\app\build.gradle"') do set VERSION=%%~v
echo Implementation-Version: %VERSION%> "%OUT%\manifest.txt"

if exist "%OUT%\ti5x-gui.jar" del "%OUT%\ti5x-gui.jar"
"%JBIN%jar" --create --file "%OUT%\ti5x-gui.jar" --manifest "%OUT%\manifest.txt" --main-class net.obry.ti5x.desktop.Main -C "%CLASSES%" . || exit /b 1
echo Built %OUT%\ti5x-gui.jar
