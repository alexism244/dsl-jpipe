#!/bin/sh
set -eu

OUT="${1:-/host-out}"
mkdir -p "$OUT"

cd /app/embeddeds/groovy/GroovuinoML
for f in scripts/*.groovy; do
    name="$(basename "$f" .groovy)"
    echo "  $name"
    java -jar target/dsl-groovy-1.0-jar-with-dependencies.jar "$f" \
        > "$OUT/${name}.ino"
done

echo
echo "Done. Files written to: $OUT"
ls -1 "$OUT"
