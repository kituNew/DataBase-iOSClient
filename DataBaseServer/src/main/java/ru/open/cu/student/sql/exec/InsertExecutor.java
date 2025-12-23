package ru.open.cu.student.sql.exec;

import ru.open.cu.student.catalog.model.TableDefinition;
import ru.open.cu.student.storage.Row;
import ru.open.cu.student.storage.TID;

import java.util.List;
import java.util.Optional;

public class InsertExecutor implements Executor {

    private final ExecutionContext ctx;
    private final TableDefinition table;
    private final Row row;

    private boolean emitted = false;
    private TID insertedTid;

    public InsertExecutor(ExecutionContext ctx, TableDefinition table, Row row) {
        this.ctx = ctx;
        this.table = table;
        this.row = row;
    }

    @Override
    public void open() {
        byte[] bytes = ctx.rowSerializer().serialize(row, table);
        insertedTid = ctx.tableHeap().insert(table, bytes);
        ctx.indexManager().onInsert(table, row, insertedTid);
        ctx.catalog().save();
        emitted = false;
    }

    @Override
    public Optional<Row> next() {
        if (emitted) return Optional.empty();
        emitted = true;
        return Optional.of(new Row(List.of("INSERTED", insertedTid.pageId(), insertedTid.slotId())));
    }

    @Override
    public void close() {
    }
}
