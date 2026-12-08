@echo off
REM Compile and run MakanQ without an IDE (needs JDK 17+ on PATH)
if not exist out mkdir out
dir /s /b src\main\java\*.java > sources.txt
javac -d out @sources.txt
del sources.txt
java -cp out makanq.Main %*
