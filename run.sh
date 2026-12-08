#!/bin/sh
# Compile and run MakanQ without an IDE (needs JDK 17+)
mkdir -p out
javac -d out $(find src/main/java -name '*.java')
java -cp out makanq.Main "$@"
