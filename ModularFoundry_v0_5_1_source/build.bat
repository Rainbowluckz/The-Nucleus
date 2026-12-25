@echo off
setlocal
if not exist "libs\desktop.jar" (
  echo ERROR: Copy Mindustry v160.7 desktop.jar to libs\desktop.jar first.
  exit /b 1
)
if not exist "build\classes" mkdir "build\classes"
dir /s /b src\*.java > build\sources.txt
javac -encoding UTF-8 -source 17 -target 17 -cp "libs\desktop.jar" -d "build\classes" @build\sources.txt
if errorlevel 1 exit /b 1
jar --create --file "ModularFoundry_v0_5_1.jar" -C "build\classes" . -C . mod.hjson -C . sprites
if errorlevel 1 exit /b 1
echo Built ModularFoundry_v0_5_1.jar
