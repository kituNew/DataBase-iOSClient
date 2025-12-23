package ru.open.cu.student.catalog.operation.impl;

import ru.open.cu.student.catalog.manager.CatalogManager;
import ru.open.cu.student.catalog.operation.OperationManager;
import ru.open.cu.student.index.IndexManager;
import ru.open.cu.student.storage.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Non-SQL operations (legacy labs).
 * SQL pipeline MUST be used for query execution, but this class is kept for integration completeness.
 */
public class DefaultOperationManager implements OperationManager {

    private final CatalogManager catalog;
    private final TableHeap heap;
    private final RowSerializer serializer;
    private final IndexManager indexManager;

    public DefaultOperationManager(CatalogManager catalog, TableHeap heap, RowSerializer serializer, IndexManager indexManager) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.heap = Objects.requireNonNull(heap, "heap");
        this.serializer = Objects.requireNonNull(serializer, "serializer");
        this.indexManager = Objects.requireNonNull(indexManager, "indexManager");
    }

    @Override
    public void insert(String tableName, List<Object> values) {
        var table = catalog.getTable(tableName);
        if (table == null) throw new IllegalArgumentException("Table not found: " + tableName);
        Row row = new Row(values);
        byte[] bytes = serializer.serialize(row, table);
        TID tid = heap.insert(table, bytes);
        indexManager.onInsert(table, row, tid);
        if (catalog instanceof ru.open.cu.student.catalog.manager.impl.PersistentCatalogManager pcm) {
            pcm.save();
        }
    }

    @Override
    public List<Object> select(String tableName, List<String> columnNames) {
        var table = catalog.getTable(tableName);
        if (table == null) throw new IllegalArgumentException("Table not found: " + tableName);
        List<Integer> proj = new ArrayList<>();
        for (String c : columnNames) {
            int idx = table.columnIndex(c);
            if (idx < 0) throw new IllegalArgumentException("Unknown column: " + c);
            proj.add(idx);
        }
        List<Object> out = new ArrayList<>();
        for (TupleRecord tr : heap.scan(table)) {
            Row row = serializer.deserialize(tr.bytes(), table);
            List<Object> projected = new ArrayList<>();
            for (int i : proj) projected.add(row.get(i));
            out.add(projected);
        }
        return out;
    }
}
