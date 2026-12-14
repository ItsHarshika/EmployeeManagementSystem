@echo off
cd /d "%~dp0"
if not exist lib\sqlite-jdbc.jar curl -fL -o lib\sqlite-jdbc.jar https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.42.0.0/sqlite-jdbc-3.42.0.0.jar
javac -d out -sourcepath src src\ems\Main.java && java -cp "out;lib\sqlite-jdbc.jar" ems.Main
pause
