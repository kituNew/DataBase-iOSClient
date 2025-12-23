package ru.open.cu.student.sql.exec;

import ru.open.cu.student.catalog.manager.impl.PersistentCatalogManager;
import ru.open.cu.student.index.IndexManager;
import ru.open.cu.student.memory.buffer.BufferPoolManager;
import ru.open.cu.student.storage.PageAllocator;
import ru.open.cu.student.storage.RowSerializer;
import ru.open.cu.student.storage.TableHeap;

import java.nio.file.Path;
import java.util.Objects;

public class ExecutionContext {
    private final Path dbRoot;
    private final PersistentCatalogManager catalog;
    private final BufferPoolManager bpm;
    private final PageAllocator allocator;
    private final TableHeap tableHeap;
    private final RowSerializer rowSerializer;
    private final IndexManager indexManager;

    public ExecutionContext(Path dbRoot, PersistentCatalogManager catalog, BufferPoolManager bpm, PageAllocator allocator, TableHeap tableHeap, RowSerializer rowSerializer, IndexManager indexManager) {
        this.dbRoot = Objects.requireNonNull(dbRoot, "dbRoot");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.bpm = Objects.requireNonNull(bpm, "bpm");
        this.allocator = Objects.requireNonNull(allocator, "allocator");
        this.tableHeap = Objects.requireNonNull(tableHeap, "tableHeap");
        this.rowSerializer = Objects.requireNonNull(rowSerializer, "rowSerializer");
        this.indexManager = Objects.requireNonNull(indexManager, "indexManager");
    }

    public Path dbRoot() { return dbRoot; }
    public PersistentCatalogManager catalog() { return catalog; }
    public BufferPoolManager bpm() { return bpm; }
    public PageAllocator allocator() { return allocator; }
    public TableHeap tableHeap() { return tableHeap; }
    public RowSerializer rowSerializer() { return rowSerializer; }
    public IndexManager indexManager() { return indexManager; }
}
