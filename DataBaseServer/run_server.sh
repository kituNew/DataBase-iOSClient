#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
if [ ! -d target/classes ]; then
  ./build.sh
fi
java -Ddbms.log=true -cp target/classes ru.open.cu.student.dbms.server.DbServerMain "$@"
