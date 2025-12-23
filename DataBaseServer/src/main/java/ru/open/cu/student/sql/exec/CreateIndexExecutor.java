package ru.open.cu.student.sql.exec;

import ru.open.cu.student.catalog.model.TableDefinition;
import ru.open.cu.student.index.IndexType;
import ru.open.cu.student.storage.Row;

import java.util.List;
import java.util.Optional;

public class CreateIndexExecutor implements Executor {

    private final ExecutionContext ctx;
    private final String indexName;
    private final TableDefinition table;
    private final String columnName;

    private boolean emitted = false;

    public CreateIndexExecutor(ExecutionContext ctx, String indexName, TableDefinition table, String columnName) {
        this.ctx = ctx;
        this.indexName = indexName;
        this.table = table;
        this.columnName = columnName;
    }

    @Override
    public void open() {
        ctx.indexManager().createAndBuildIndex(indexName, table, columnName, IndexType.BTREE, ctx.tableHeap(), ctx.rowSerializer());
        emitted = false;
    }

    @Override
    public Optional<Row> next() {
        if (emitted) return Optional.empty();
        emitted = true;
        return Optional.of(new Row(List.of("OK")));
    }

    @Override
    public void close() {
    }
}
