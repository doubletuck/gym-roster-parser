#!/bin/sh
# Command line interface for the gym roster parser. Run `bin/cli.sh --help` for usage.
# Build the jar first with: mvn package
ROOT_DIR=$(cd "$(dirname "$0")/.." && pwd)
JAR="$ROOT_DIR/target/gym-roster-parser.jar"

if [ ! -f "$JAR" ]; then
    echo "Cannot find $JAR. Build it first with: mvn -f \"$ROOT_DIR/pom.xml\" package" >&2
    exit 2
fi

exec java \
    -Dspring.profiles.active=cli \
    -Dgym.data-dir="$ROOT_DIR/data" \
    -Dlogging.file.name="$ROOT_DIR/logs/application.log" \
    -jar "$JAR" "$@"
