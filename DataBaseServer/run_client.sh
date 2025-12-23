#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
if [ ! -d target/classes ]; then
  ./build.sh
fi
java -cp target/classes ru.open.cu.student.dbms.client.DbClientMain "$@"
