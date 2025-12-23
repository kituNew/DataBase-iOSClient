#!/usr/bin/env bash
set -euo pipefail
SRC_ROOT=/mnt/data
DST_ROOT=/mnt/data/dbms_project/src/main/java
FILES=(
  BufferPoolManager.java BufferSlot.java CatalogManager.java ColumnDefinition.java DataType.java
  DefaultBufferPoolManager.java DirtyPageWriter.java HeapPage.java HeapPageFileManager.java HeapTuple.java
  TupleSerializer.java HeapTupleSerializer.java OperationManager.java Page.java PageFileManager.java Replacer.java
  TableDefinition.java TypeDefinition.java
)
for f in "${FILES[@]}"; do
  pkg=$(grep -m1 '^package ' "$SRC_ROOT/$f" | sed -E 's/package ([^;]+);/\1/')
  dir="$DST_ROOT/$(echo "$pkg" | tr '.' '/')"
  mkdir -p "$dir"
  cp "$SRC_ROOT/$f" "$dir/"
done
