#!/bin/sh
set -eu
mkdir -p target/classes
javac --release 11 -d target/classes src/main/java/com/example/order/*.java
