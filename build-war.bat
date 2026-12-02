@echo off
rem Builds target\timetrack.war WITHOUT Maven.
rem Usage:  build-war.bat "C:\path\to\tomcat\lib\servlet-api.jar"
rem Needs a JDK 17+ and the MySQL connector jar in lib\. Tomcat 9 (javax.servlet) is required.
if "%~1"=="" (echo Give the path to Tomcat's lib\servlet-api.jar as the first argument & exit /b 1)
cd /d "%~dp0"
if exist target rmdir /s /q target
mkdir target\classes target\war\WEB-INF\classes target\war\WEB-INF\lib
dir /s /b src\main\java\*.java > target\sources.txt
javac --release 17 -encoding UTF-8 -cp "%~1" -d target\classes @target\sources.txt || exit /b 1
xcopy /e /i /q /y target\classes target\war\WEB-INF\classes >nul
xcopy /e /i /q /y src\main\webapp target\war >nul
if exist src\main\resources xcopy /e /i /q /y src\main\resources target\war\WEB-INF\classes >nul
copy /y lib\*.jar target\war\WEB-INF\lib >nul
cd target\war && jar cf ..\timetrack.war . && cd ..\..
echo Built target\timetrack.war - copy it to Tomcat's webapps folder
