#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -Xlint:-options -encoding UTF-8 -d "$work" \
    app/src/fr/elotoha/briques/World.java tests/WorldTest.java
java -cp "$work" fr.elotoha.briques.WorldTest
