package ru.open.cu.student.sql.exec;

import ru.open.cu.student.catalog.model.TableDefinition;
import ru.open.cu.student.storage.Row;
import ru.open.cu.student.storage.TupleRecord;

import java.util.Iterator;
import java.util.Optional;

public class SeqScanExecutor implements Executor {

    private final ExecutionContext ctx;
    private final TableDefinition table;
    private Iterator<TupleRecord> it;

    public SeqScanExecutor(ExecutionContext ctx, TableDefinition table) {
        this.ctx = ctx;
        this.table = table;
    }

    @Override
    public void open() {
        it = ctx.tableHeap().scan(table).iterator();
    }

    @Override
    public Optional<Row> next() {
        if (it == null) throw new IllegalStateException("Executor not opened");
        if (!it.hasNext()) return Optional.empty();
        TupleRecord tr = it.next();
        Row row = ctx.rowSerializer().deserialize(tr.bytes(), table);
        return Optional.of(row);
    }

    @Override
    public void close() {
        it = null;
    }
}
