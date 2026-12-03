#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p artifacts/core-classes
javac -d artifacts/core-classes app/src/main/java/com/pinhaokan/collage/core/*.java app/src/test/java/com/pinhaokan/collage/core/*.java
java -Djava.awt.headless=true -cp artifacts/core-classes com.pinhaokan.collage.core.CoreTest
