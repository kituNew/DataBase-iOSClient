#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
if [ -d target ]; then
  chmod -R u+w target 2>/dev/null || true
  rm -rf target
fi
mkdir -p target/classes
find src/main/java -name '*.java' > sources.txt
javac -encoding UTF-8 -source 17 -target 17 -d target/classes @sources.txt
jar -cf target/dbms.jar -C target/classes .
echo "Built: target/dbms.jar"
