@echo off
call mvn clean package || exit /b 1

rmdir /s /q dist-input 2>nul
rmdir /s /q dist 2>nul
mkdir dist-input
copy target\LANShare-1.0-SNAPSHOT.jar dist-input\ >nul

jpackage --type app-image --name LANShare --input dist-input --main-jar LANShare-1.0-SNAPSHOT.jar --main-class com.lanshare.Main --dest dist || exit /b 1

jpackage --type app-image --name LANShare-Server --input dist-input --main-jar LANShare-1.0-SNAPSHOT.jar --main-class com.lanshare.ServerMain --win-console --dest dist || exit /b 1

echo Done. See the dist folder.