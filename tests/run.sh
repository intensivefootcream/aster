#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
dest=$(mktemp -d)
trap 'rm -rf "$dest"' EXIT
javac -encoding UTF-8 -d "$dest" app/src/main/java/io/github/intensivefootcream/aster/Engine.java tests/Check.java
java -cp "$dest" io.github.intensivefootcream.aster.Check
