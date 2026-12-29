#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
dest=$(mktemp -d)
trap 'rm -rf "$dest"' EXIT
javac -encoding UTF-8 -d "$dest" app/src/main/java/io/github/intensivefootcream/aster/Engine.java app/src/main/java/io/github/intensivefootcream/aster/Utility.java app/src/main/java/io/github/intensivefootcream/aster/Command.java app/src/main/java/io/github/intensivefootcream/aster/Conversation.java app/src/main/java/io/github/intensivefootcream/aster/Forecast.java app/src/main/java/io/github/intensivefootcream/aster/Sun.java app/src/main/java/io/github/intensivefootcream/aster/Day.java app/src/main/java/io/github/intensivefootcream/aster/Allowance.java tests/Check.java
java -cp "$dest" io.github.intensivefootcream.aster.Check
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}/platforms/android-35/android.jar"
if [ -f "$sdk" ]; then
    javac -encoding UTF-8 -cp "$dest:$sdk" -d "$dest" app/src/main/java/io/github/intensivefootcream/aster/Connections.java app/src/main/java/io/github/intensivefootcream/aster/Dialogue.java tests/CheckAuth.java
    java -cp "$dest:$sdk" io.github.intensivefootcream.aster.CheckAuth
fi
python3 -B tests/usage_helper.py
