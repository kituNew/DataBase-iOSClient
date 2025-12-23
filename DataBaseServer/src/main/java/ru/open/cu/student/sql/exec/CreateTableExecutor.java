package ru.open.cu.student.sql.exec;

import ru.open.cu.student.catalog.model.ColumnDefinition;
import ru.open.cu.student.catalog.model.TableDefinition;
import ru.open.cu.student.storage.Row;

import java.util.List;
import java.util.Optional;

public class CreateTableExecutor implements Executor {

    private final ExecutionContext ctx;
    private final String tableName;
    private final List<ColumnDefinition> columns;

    private boolean emitted = false;

    public CreateTableExecutor(ExecutionContext ctx, String tableName, List<ColumnDefinition> columns) {
        this.ctx = ctx;
        this.tableName = tableName;
        this.columns = columns;
    }

    @Override
    public void open() {
        TableDefinition td = ctx.catalog().createTable(tableName, columns);
        td.getPageIds().add(ctx.allocator().allocateNewPage());
        ctx.catalog().save();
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
